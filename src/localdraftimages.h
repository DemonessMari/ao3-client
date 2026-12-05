#pragma once
#include <QBuffer>
#include <QImageReader>
#include <QFile>
#include "commentpage.h"

namespace LocalDraftImages {
inline bool local(const QString &url){return url.size()<=1400000 && QRegularExpression("^data:image/(png|jpeg|webp);base64,[A-Za-z0-9+/]+={0,2}$").match(url).hasMatch();}
inline QImage decode(const QString &url){
 if(!local(url))return {};
 auto bytes=QByteArray::fromBase64(url.section(',',1).toLatin1(),QByteArray::AbortOnBase64DecodingErrors);QBuffer buffer(&bytes);buffer.open(QIODevice::ReadOnly);QImageReader reader(&buffer);
 const auto size=reader.size();if(!size.isValid() || size.width()>1600 || size.height()>1600)return {};return reader.read();
}
inline QString import(const QString &path,QString &error){
 QFile file(path);if(!file.open(QIODevice::ReadOnly) || file.size()>16*1024*1024){error="Choose an image smaller than 16 MB.";return {};}
 QImageReader reader(&file);reader.setAutoTransform(true);const auto size=reader.size();if(!size.isValid() || qint64(size.width())*size.height()>100000000){error="Could not open this image.";return {};}
 if(size.width()>1600 || size.height()>1600)reader.setScaledSize(size.scaled(1600,1600,Qt::KeepAspectRatio));const auto image=reader.read();if(image.isNull()){error="Could not open this image.";return {};}
 for(int edge=1600;edge>=250;edge=int(edge*.75)){
  const auto scaled=image.width()>edge || image.height()>edge?image.scaled(edge,edge,Qt::KeepAspectRatio,Qt::SmoothTransformation):image;
  QByteArray bytes;QBuffer output(&bytes);output.open(QIODevice::WriteOnly);const bool alpha=scaled.hasAlphaChannel();if(!scaled.save(&output,alpha?"PNG":"JPEG",88)){error="Could not copy this image.";return {};}
  const auto url=QString("data:image/%1;base64,").arg(alpha?"png":"jpeg")+QString::fromLatin1(bytes.toBase64());if(local(url))return url;
 }
 error="Image is too detailed. Choose a smaller image.";return {};
}
inline bool contains(const QString &html){for(const auto &n:CommentHtml::nodes(html))if(n.tag=="img"){const auto src=n.attrs.value("src").toLower();if(src.startsWith("data:") || src.startsWith("file:") || src.startsWith("content:"))return true;}return false;}
inline QString postingMessage(){return "Local images need hosted HTTPS URLs before posting to AO3. Your local draft is unchanged.";}
}
