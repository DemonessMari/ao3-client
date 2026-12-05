#pragma once
#include "formattedwork.h"
#include "imageaccessibility.h"
#include <QTextBrowser>
#include <QTextImageFormat>
#include <QNetworkAccessManager>
#include <QNetworkReply>
#include <QHostInfo>
#include <QHostAddress>
#include <QImageReader>
#include <QBuffer>
#include <QTimer>
#include <QSettings>
#include <QPainter>
#include <QPointer>
#include <QTextBlock>
#include <memory>
#include <cmath>
#include <functional>

inline bool publicContentAddress(const QHostAddress &a){
 if(a==QHostAddress::AnyIPv6 || a==QHostAddress::AnyIPv4 || a.isNull() || a.isLoopback() || a.isLinkLocal() || a.isMulticast())return false;
 bool mapped=false;const auto v=a.toIPv4Address(&mapped);
 if(a.protocol()==QAbstractSocket::IPv4Protocol || mapped)return (v>>24)!=0 && (v>>24)!=10 && (v>>24)!=127 && (v>>16)!=0xa9fe && (v>>20)!=0xac1 && (v>>16)!=0xc0a8 && (v>>22)!=0x191 && (v>>24)<224;
 const auto b=a.toIPv6Address();return (b[0]&0xfe)!=0xfc;
}
inline QString pageContentHtml(const QString &source,const QUrl &base){
 auto html=source.left(1024*1024);const QRegularExpression attributes("\\s(?:style|class|id|width|height)\\s*=\\s*(?:\"[^\"]*\"|'[^']*'|[^\\s>]+)",QRegularExpression::CaseInsensitiveOption);html.remove(attributes);
 const QRegularExpression urls("\\b(src|href)=(\"[^\"]*\"|'[^']*')",QRegularExpression::CaseInsensitiveOption);auto matches=urls.globalMatch(html);QVector<QPair<QPair<int,int>,QString>> replacements;
 while(matches.hasNext()){auto m=matches.next();auto value=m.captured(2).mid(1,m.captured(2).size()-2);QTextDocument decoded;decoded.setHtml(value);value=decoded.toPlainText();if(value.startsWith("data:image/"))continue;const auto url=base.resolved(QUrl(value));replacements.prepend({{int(m.capturedStart(2)),int(m.capturedLength(2))},"\""+url.toString(QUrl::FullyEncoded).toHtmlEscaped()+"\""});}
 for(const auto &r:replacements)html.replace(r.first.first,r.first.second,r.second);return staticReadingHtml(html);
}
class PageContentBrowser:public QTextBrowser {
 QNetworkAccessManager network;QSet<QUrl> pending;QHash<QUrl,QImage> images;int active=0,generation=0;QList<QUrl> queue;qint64 decodedBytes=0;int imagePixels=4*1024*1024;
 QImage placeholder(const QString &text)const{QImage image(240,60,QImage::Format_ARGB32_Premultiplied);image.fill(palette().color(QPalette::Base));QPainter p(&image);p.setPen(palette().color(QPalette::Text));p.drawText(image.rect(),Qt::AlignCenter,text);return image;}
 void resizeImages(){for(auto block=document()->begin();block.isValid();block=block.next())for(auto i=block.begin();!i.atEnd();++i){auto fragment=i.fragment();if(!fragment.isValid() || !fragment.charFormat().isImageFormat())continue;auto format=fragment.charFormat().toImageFormat();const auto image=images.value(QUrl(format.name()));if(image.isNull())continue;const qreal width=qMin(image.width(),qMax(100,viewport()->width()-32));format.setWidth(width);format.setHeight(width*image.height()/image.width());QTextCursor cursor(document());cursor.setPosition(fragment.position());cursor.setPosition(fragment.position()+fragment.length(),QTextCursor::KeepAnchor);cursor.setCharFormat(format);}}
 void next(){while(active<4 && !queue.isEmpty()){const auto url=queue.takeFirst();++active;fetch(url,url,0);}}
 void finish(const QUrl &original,QImage image){if(!image.isNull() && decodedBytes+image.sizeInBytes()>32*1024*1024)image={};if(!image.isNull() && decodedBytes+image.sizeInBytes()<=32*1024*1024){images[original]=image;decodedBytes+=image.sizeInBytes();}document()->addResource(QTextDocument::ImageResource,original,image.isNull()?placeholder("Image unavailable"):adjustedContentImage(image));--active;resizeImages();document()->markContentsDirty(0,document()->characterCount());viewport()->update();if(imagesChanged)imagesChanged();next();}
 void fetch(const QUrl &original,const QUrl &url,int redirects){
  if(redirects>3 || url.scheme()!="https" || url.host().isEmpty() || !url.userInfo().isEmpty() || url.port(443)!=443){finish(original,{});return;}
  const auto revision=generation;QHostInfo::lookupHost(url.host(),this,[this,original,url,redirects,revision](const QHostInfo &host){
   if(revision!=generation)return;
   if(host.error()!=QHostInfo::NoError || host.addresses().isEmpty()){finish(original,{});return;}for(const auto &address:host.addresses())if(!publicContentAddress(address)){finish(original,{});return;}
   QNetworkRequest request(url);request.setAttribute(QNetworkRequest::RedirectPolicyAttribute,QNetworkRequest::ManualRedirectPolicy);request.setAttribute(QNetworkRequest::CookieLoadControlAttribute,QNetworkRequest::Manual);request.setAttribute(QNetworkRequest::CookieSaveControlAttribute,QNetworkRequest::Manual);request.setRawHeader("User-Agent","AO3Client (Content image)");request.setRawHeader("Referer","https://archiveofourown.org/");request.setTransferTimeout(15000);
   auto *reply=network.get(request);auto bytes=std::make_shared<QByteArray>();connect(reply,&QIODevice::readyRead,this,[reply,bytes]{*bytes+=reply->readAll();if(bytes->size()>4*1024*1024)reply->abort();});
   connect(reply,&QNetworkReply::finished,this,[this,reply,bytes,original,url,redirects,revision]{if(revision!=generation){reply->deleteLater();return;}*bytes+=reply->readAll();const int status=reply->attribute(QNetworkRequest::HttpStatusCodeAttribute).toInt();const auto target=url.resolved(reply->attribute(QNetworkRequest::RedirectionTargetAttribute).toUrl());const bool ok=reply->error()==QNetworkReply::NoError;reply->deleteLater();if(status>=300 && status<400){fetch(original,target,redirects+1);return;}QImage image;if(ok && bytes->size()<=4*1024*1024){QBuffer buffer(bytes.get());buffer.open(QIODevice::ReadOnly);QImageReader reader(&buffer);const auto size=reader.size();if(size.isValid() && size.width()<=32768 && size.height()<=32768){const double factor=qMin(1.0,std::sqrt(double(imagePixels)/(double(size.width())*size.height())));reader.setScaledSize(QSize(qMax(1,int(size.width()*factor)),qMax(1,int(size.height()*factor))));if(QList<QByteArray>{"png","jpeg","jpg","gif","webp"}.contains(reader.format()))image=reader.read();}}finish(original,image);});
  });
 }
protected:
 QVariant loadResource(int type,const QUrl &url)override{
  if(type!=QTextDocument::ImageResource)return {};
  if(images.contains(url))return adjustedContentImage(images.value(url));
  if(url.scheme()=="data"){if(url.toString().size()>6*1024*1024)return {};auto data=QByteArray::fromBase64(url.toString().section(',',1).toLatin1());if(data.size()>4*1024*1024)return {};QBuffer buffer(&data);buffer.open(QIODevice::ReadOnly);QImageReader reader(&buffer);const auto size=reader.size();if(!size.isValid() || size.width()>32768 || size.height()>32768 || !QList<QByteArray>{"png","jpeg","jpg","gif","webp"}.contains(reader.format()))return {};const double factor=qMin(1.0,std::sqrt(double(imagePixels)/(double(size.width())*size.height())));reader.setScaledSize(QSize(qMax(1,int(size.width()*factor)),qMax(1,int(size.height()*factor))));const auto image=reader.read();if(decodedBytes+image.sizeInBytes()>32*1024*1024)return {};images[url]=image;decodedBytes+=image.sizeInBytes();return adjustedContentImage(image);}
  if(!QSettings().value("reader/loadContentImages",true).toBool())return placeholder("Web images are off");
  if(!pending.contains(url) && pending.size()<100){pending.insert(url);queue.append(url);QTimer::singleShot(0,this,[this]{next();});}
  return placeholder("Loading image…");
 }
 void resizeEvent(QResizeEvent *event)override{QTextBrowser::resizeEvent(event);resizeImages();}
public:
 std::function<void()> imagesChanged;
 explicit PageContentBrowser(QWidget *parent=nullptr):QTextBrowser(parent),network(this){setOpenLinks(false);setOpenExternalLinks(false);document()->setDefaultStyleSheet("p{margin-top:0;margin-bottom:12px}h1,h2,h3,h4{margin-top:18px;margin-bottom:8px}blockquote{margin-left:16px}li{margin-bottom:6px}");}
 void setContent(const QString &html,const QUrl &base){++generation;for(auto *reply:network.findChildren<QNetworkReply*>()){reply->disconnect(this);reply->abort();reply->deleteLater();}queue.clear();pending.clear();images.clear();decodedBytes=0;active=0;imagePixels=8*1024*1024/qMax(1,qMin(100,html.count(QRegularExpression("<img\\b",QRegularExpression::CaseInsensitiveOption))));setHtml(pageContentHtml(html,base));}
};
