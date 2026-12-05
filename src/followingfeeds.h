#pragma once
#include <QUrl>
#include <QRegularExpression>
#include <QXmlStreamReader>
#include <QJsonArray>
#include <QJsonObject>
#include <QJsonDocument>
#include <QSettings>
inline QString followingFeedPath(const QString &value){const auto url=QUrl("https://archiveofourown.org").resolved(QUrl(value.trimmed()));const auto path=url.path(QUrl::FullyEncoded);return url.scheme()=="https" && url.host()=="archiveofourown.org" && url.userInfo().isEmpty() && url.port(443)==443 && !url.hasQuery() && QRegularExpression("^/tags/[^/]+/feed(?:\\.atom)?$").match(path).hasMatch()?path:QString();}
inline QJsonArray parseFollowingFeed(const QString &xml,const QString &source){
 if(xml.size()>1024*1024)return {};QXmlStreamReader reader(xml);bool recognized=false,entry=false;QString title,date,target;QJsonArray result;
 while(!reader.atEnd()){reader.readNext();if(reader.isStartElement()){const auto name=reader.name();if(name==u"feed")recognized=reader.namespaceUri()==u"http://www.w3.org/2005/Atom";else if(name==u"entry"){entry=true;title.clear();date.clear();target.clear();}else if(entry && name==u"title")title=reader.readElementText(QXmlStreamReader::IncludeChildElements).left(500);else if(entry && name==u"updated")date=reader.readElementText().left(100);else if(entry && name==u"link" && (reader.attributes().value("rel").isEmpty() || reader.attributes().value("rel")==u"alternate")){auto url=QUrl("https://archiveofourown.org").resolved(QUrl(reader.attributes().value("href").toString()));if(url.scheme()=="https" && url.host()=="archiveofourown.org" && url.userInfo().isEmpty() && url.port(443)==443 && QRegularExpression("^/works/[0-9]+$").match(url.path()).hasMatch())target=url.path();}}
 else if(reader.isEndElement() && reader.name()==u"entry"){entry=false;if(!target.isEmpty())result.append(QJsonObject{{"target",target},{"title",title},{"updated",date},{"feed",source}});if(result.size()>=200)break;}}
 return recognized && !reader.hasError()?result:QJsonArray();
}
inline QJsonArray savedFollowingUpdates(){const auto values=QJsonDocument::fromJson(QSettings().value("feeds/updates").toByteArray()).array();QJsonArray result;for(const auto &value:values){const auto item=value.toObject();if(!followingFeedPath(item.value("feed").toString()).isEmpty() && QRegularExpression("^/works/[0-9]+$").match(item.value("target").toString()).hasMatch())result.append(item);if(result.size()>=200)break;}return result;}
