#pragma once
#include "nativetools.h"
#include <QSet>
struct NewsArticle{QString title,target,date,excerpt;};
inline QList<NewsArticle> newsArticles(const QString &html){
 ArchivePages::Document d(html.left(1024*1024));QList<NewsArticle> result;QSet<QString> seen;
 for(int post:d.select("div",{"news","module","group"})){
  if(d.list[post].attrs.value("role")!="article")continue;
  int heading=d.first("h3",{"heading"},post);if(heading<0)heading=d.first("h2",{"heading"},post);if(heading<0)continue;
  const int link=d.first("a",{},heading);if(link<0)continue;const auto route=NativeTools::route(d.list[link].attrs.value("href"),{});const auto target=QUrl(route).path();if(!QRegularExpression("^/admin_posts/[0-9]+$").match(target).hasMatch() || seen.contains(target))continue;
  auto excerpt=d.textAt(d.first({}, {"userstuff"},post,false)).simplified();if(excerpt.size()>280){excerpt=excerpt.left(280);const int space=excerpt.lastIndexOf(' ');if(space>0)excerpt.truncate(space);excerpt+="…";}
  result.append({d.textAt(heading),target,d.textAt(d.first("dd",{"published"},post)),excerpt});seen.insert(target);if(result.size()==100)break;
 }
 return result;
}
inline QPair<QString,QString> newsPageLinks(const ToolPage &page){
 auto number=[](const QString &path){const auto route=NativeTools::route(path,{});if(QUrl(route).path()!="/admin_posts")return 0;const QUrl url(route);return !url.hasQuery()?1:QUrlQuery(url).queryItemValue("page").toInt();};const int current=qMax(1,number(page.source));QPair<QString,QString> links;
 for(const auto &item:page.links){const int target=number(item.second);if(target>0 && target==current-1)links.first=item.second;if(target==current+1)links.second=item.second;}return links;
}
inline QString newsPreviewHtml(const ToolPage &page){
 const auto posts=newsArticles(page.contentHtml);if(posts.isEmpty())return page.contentHtml;QString html;
 for(const auto &post:posts){if(!html.isEmpty())html+="<hr>";html+="<h2><a href=\""+post.target.toHtmlEscaped()+"\">"+post.title.toHtmlEscaped()+"</a></h2>";if(!post.date.isEmpty())html+="<p><small>"+post.date.toHtmlEscaped()+"</small></p>";html+="<p>"+post.excerpt.toHtmlEscaped()+"</p>";}
 const auto links=newsPageLinks(page);if(!links.first.isEmpty() || !links.second.isEmpty()){html+="<hr><table width=\"100%\"><tr><td>";if(!links.first.isEmpty())html+="<a href=\""+links.first.toHtmlEscaped()+"\">Previous</a>";html+="</td><td align=\"right\">";if(!links.second.isEmpty())html+="<a href=\""+links.second.toHtmlEscaped()+"\">Next</a>";html+="</td></tr></table>";}return html;
}
