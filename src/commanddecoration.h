#pragma once
#include "actionicon.h"
#include <QPushButton>
#include <QMenu>
#include <QCursor>
#include <QTimer>
#include <QPointer>
inline QString commandIcon(const QString &label){
 const auto t=label.toLower().trimmed();
 if(t=="news" || t=="ao3 news")return "news";if(t=="news feed")return "feed";
 if(t=="edit profile" || t=="edit")return "edit";
 if(t=="sepia")return "tint";if(t=="author notes")return "notes";
 if(t=="show original")return "undo";
 if(t=="original formatting" || t=="original formatting and work skin")return "formatting";
 if(t=="preview" || t=="view formatted preview")return "preview";
 if(t=="library")return "books";if(t=="manage works")return "manage";
 if(t=="challenge sign-ups")return "signup";
 if(t=="save export")return "download";
 if(t.startsWith("reset") || t=="start over")return "undo";

 if(t.contains("delete") || t.startsWith("remove") || t.startsWith("discard") || t=="clear profile picture cache")return "delete";
 if(t.startsWith("save offline"))return "download";
 if(t=="save current copy offline" || t=="update offline copy")return "refresh";
 if(t.startsWith("export") || t=="save full fic as text")return "download";
 if(t=="import skin")return "upload";
 if(t=="use ao3 picture" || t=="start from the beginning")return "undo";
 if(t=="settings" || t=="account settings" || t=="reading settings")return "gear";
 if(t=="ao3 preferences" || t=="preferences")return "settings";
 if(t=="manage works")return "checklist";
 if(t=="post a work")return "publish";
 if(t=="drafts" || t=="change username")return "edit";
 if(t=="blocked users")return "blocked";if(t=="muted users")return "muted";
 if(t=="account overview" || t=="pseuds" || t=="profile pictures and pseuds")return "identity";

 if(t=="light")return "sun";if(t=="dark")return "moon";if(t=="sepia")return "document";if(t=="reading appearance")return "text-settings";if(t=="image adjustments")return "settings";
 if(t=="image vision mode")return "eye";if(t=="filters" || t=="edit search")return "funnel";
 if(t=="reading history" || t=="ao3 reading history" || t=="history" || t=="recent")return "history";
 if(t=="assignments")return "checklist";if(t=="claims")return "flag";if(t=="invitations")return "invite";if(t=="inbox")return "inbox";if(t=="co-creator requests")return "people";
 if(t=="bookmark work" || t=="edit local bookmark" || t=="local bookmark")return "saved-work";

 if(t.startsWith("previous") || t=="back to reader")return "previous";if(t.startsWith("next"))return "next";
 if(t=="paste")return "clipboard";if(t=="translate")return "language";
 if(t=="open in browser" || t=="link" || t=="unlink")return t=="unlink"?"unlink":"link";
 if(t.startsWith("clear history") || t=="clear entire ao3 history")return "delete";
 if(t=="fandoms")return "folder";if(t=="load" || t=="read" || t=="read fic" || t=="read from here")return "document";

 if(QStringList{"pdf","epub","html","mobi","azw3","txt"}.contains(t))return "download";
 if(t=="gifts")return "gift";if(t=="statistics")return "chart";if(t.contains("skin"))return "palette";
 if(t.contains("password") || t=="account security")return "key";
 if(t.contains("tag sets") || t=="tags" || t=="add tag")return "tag";
 if(t.contains("co-creator") || t.contains("blocked users") || t.contains("muted users") || t.contains("username"))return "person";
 if(t=="assignments" || t=="claims" || t=="challenge sign-ups" || t=="confirm" || t=="submit" || t=="accept")return "check";
 if(t=="invitations")return "mail";if(t.startsWith("import"))return "upload";
 if(t=="related works" || t.contains("website") || t=="open page on ao3")return "link";
 if(t.startsWith("save "))return "check";

 if(t.startsWith("unsubscribe"))return "unsubscribe";if(t.contains("subscri"))return "subscribe";
 if(t.contains("report abuse"))return "warning";if(t.contains("bookmark"))return t.contains("ao3")?"bookmark-online":"bookmark";
 if(t.contains("delete") || t.startsWith("remove") || t.startsWith("discard"))return "delete";
 if(t.contains("offline") || t.contains("download") || t.startsWith("export"))return "download";
 if(t.contains("comment"))return "comments";if(t.contains("fullscreen"))return "fullscreen";if(t.contains("aloud"))return "speech";
 if(t.contains("refresh") || t.startsWith("reset") || t.startsWith("reload") || t.startsWith("update"))return "refresh";
 if(t.contains("picture") || t.contains("image"))return "picture";if(t.contains("crop"))return "crop";
 if(t.contains("search") || t.contains("browse"))return "search";if(t.contains("filter"))return "funnel";
 if(t.contains("profile") || t.contains("account") || t.contains("pseud") || t.contains("sign in"))return "person";
 if(t.contains("inbox") || t.contains("support") || t.contains("email"))return "mail";
 if(t.contains("settings") || t.contains("appearance") || t.contains("preferences") || t.contains("accessibility") || t.contains("adjustment"))return "gear";
 if(t=="save" || t.startsWith("apply") || t.startsWith("check") || t.startsWith("mark as read"))return "check";
 if(t=="cancel" || t=="close" || t.contains("sign out"))return "close";
 if(t.contains("history") || t.contains("later"))return "clock";
 if(t.contains("collection") || t.contains("challenge") || t.contains("library"))return "folder";
 if(t.contains("help") || t.contains("polic") || t.contains("privacy") || t.contains("license") || t.contains("about") || t.contains("known issues"))return "info";
 if(t.contains("work") || t.contains("writing") || t.contains("draft") || t.contains("series") || t.contains("notes") || t.contains("news"))return "document";
 return {};
}
class CommandDecoration final:public QObject {
public:using QObject::QObject;
 bool eventFilter(QObject *object,QEvent *event)override{
  if(auto *menu=qobject_cast<QMenu *>(object)){
   if(event->type()==QEvent::Show)for(auto *a:menu->actions()){if(a->isSeparator())continue;const auto kind=commandIcon(a->text());if(a->icon().isNull() && !kind.isEmpty())setActionIcon(a,kind,menu);}
   if(event->type()==QEvent::Hide){menu->setActiveAction(nullptr);QTimer::singleShot(0,qApp,[]{if(auto *popup=qobject_cast<QMenu *>(QApplication::activePopupWidget());popup && popup->isVisible())return;for(auto *w:QApplication::allWidgets())if(auto *b=qobject_cast<QPushButton *>(w);b && b->menu()){b->setDown(false);if(!b->rect().contains(b->mapFromGlobal(QCursor::pos()))){b->setAttribute(Qt::WA_UnderMouse,false);QEvent leave(QEvent::Leave);QApplication::sendEvent(b,&leave);}b->update();}});}
  }
  if(event->type()==QEvent::PaletteChange)if(auto *b=qobject_cast<QPushButton *>(object);b && b->property("autoCommandIcon").toBool())b->setIcon(actionIcon(commandIcon(b->text()),b->palette()));
  if((event->type()==QEvent::Show || event->type()==QEvent::Paint))if(auto *b=qobject_cast<QPushButton *>(object);b && !b->isFlat() && !b->property("accountAvatar").toBool() && (b->icon().isNull() || b->property("autoCommandIcon").toBool()) && b->property("commandIconLabel").toString()!=b->text()){
    const auto kind=commandIcon(b->text());b->setProperty("commandIconLabel",b->text());if(!kind.isEmpty()){b->setProperty("autoCommandIcon",true);b->setIcon(actionIcon(kind,b->palette()));}
  }
  return false;
 }
};
inline void installCommandDecoration(){static bool installed=false;if(!installed){qApp->installEventFilter(new CommandDecoration(qApp));installed=true;}}
