#include "flowlayout.h"
#pragma once
#include "pagecontent.h"
#include "actionicon.h"
#include <QProcess>
#include <QLabel>
#include <QPushButton>
#include <QSplitter>
#include <QDialog>
#include <QCoreApplication>
#include <QFormLayout>
#include <QLineEdit>
#include <QListWidget>
#include <QStackedWidget>
#include <QJsonDocument>
#include <QJsonObject>
#include <QJsonArray>
#include <QDesktopServices>
#include <QStandardPaths>
#include <QMessageBox>
#include <QFile>
#include <QCheckBox>
#ifdef AO3_WEBENGINE
#include <QWebEngineView>
#include <QWebEngineProfile>
#include <QWebEngineCookieStore>
#include <QWebEngineSettings>
#include <QWebEngineNewWindowRequest>
#endif
inline bool mailWebUrl(const QUrl &url){return url.isValid() && url.scheme()=="https" && !url.host().isEmpty() && url.userInfo().isEmpty() && url.port(443)==443;}
#ifdef AO3_WEBENGINE
class MailWebPage:public QWebEnginePage{
public:using QWebEnginePage::QWebEnginePage;
protected:bool acceptNavigationRequest(const QUrl &url,NavigationType,bool mainFrame)override{return !mainFrame || mailWebUrl(url);}
};
#endif
class MailWidget:public QWidget{
 QProcess process;QTimer timeout;QLineEdit *host,*user,*password,*folder;QListWidget *list;PageContentBrowser *body;QWidget *setup;QLabel *status;QPushButton *refresh;QPointer<QDialog> webDialog;QString currentHtml;QCheckBox *images;bool fetchingBody=false;QString validity;QStringList listedAccount;
 void displayBody(){auto html=currentHtml;if(!images->isChecked())html.remove(QRegularExpression("<img\\b[^>]*>",QRegularExpression::CaseInsensitiveOption));body->setContent(html,QUrl("https://archiveofourown.org/"));}
 void request(const QString &uid={}){
  if(process.state()!=QProcess::NotRunning)return;
  if(host->text().trimmed().isEmpty() || user->text().isEmpty() || password->text().isEmpty()){setup->show();status->setText("Enter the IMAP host, username and app password.");return;}
  QFile script(":/mail_inbox.py");if(!script.open(QIODevice::ReadOnly)){status->setText("Mail adapter is unavailable.");return;}
  const auto python=QStandardPaths::findExecutable("python3");if(python.isEmpty()){status->setText("Python 3 is required for the in-app inbox.");return;}
  if(!uid.isEmpty() && listedAccount!=QStringList{host->text().trimmed(),user->text(),folder->text()}){status->setText("Refresh this inbox first.");return;}setup->setEnabled(false);fetchingBody=!uid.isEmpty();status->setText("Loading mail…");refresh->setEnabled(false);process.setProgram(python);process.setArguments({"-I","-c",QString::fromUtf8(script.readAll())});process.start();
  if(!process.waitForStarted(1000)){setup->setEnabled(true);refresh->setEnabled(true);status->setText("Mail adapter could not start.");return;}
  QJsonObject request{{"host",host->text().trimmed()},{"user",user->text()},{"password",password->text()},{"folder",folder->text()},{"uid",uid},{"validity",validity}};process.write(QJsonDocument(request).toJson(QJsonDocument::Compact)+"\n");process.closeWriteChannel();timeout.start(60000);
 }
public:
 explicit MailWidget(QWidget *parent=nullptr):QWidget(parent),process(this),timeout(this){
  auto *layout=new QVBoxLayout(this);layout->setContentsMargins(16,16,16,16);layout->setSpacing(16);auto *barWidget=new QWidget(this);auto *bar=new FlowLayout(barWidget);bar->setContentsMargins(0,0,0,0);bar->setSpacing(12);layout->addWidget(barWidget);auto *title=new QLabel("Mail",this);bar->addWidget(title);
  auto *account=new QPushButton("Account",this);setActionIcon(account,"person");bar->addWidget(account);refresh=new QPushButton("Refresh",this);setActionIcon(refresh,"refresh");bar->addWidget(refresh);connect(refresh,&QPushButton::clicked,this,[this]{request();});
  auto *disconnect=new QPushButton("Disconnect",this);setActionIcon(disconnect,"logout");bar->addWidget(disconnect);connect(disconnect,&QPushButton::clicked,this,[this]{process.kill();timeout.stop();password->clear();currentHtml.clear();body->clear();list->clear();setup->show();status->clear();});
  auto *external=new QPushButton("Open mail app",this);setActionIcon(external,"link");bar->addWidget(external);connect(external,&QPushButton::clicked,this,[]{QDesktopServices::openUrl(QUrl("mailto:"));});
  setup=new QWidget(this);auto *form=new QFormLayout(setup);form->setRowWrapPolicy(QFormLayout::WrapLongRows);form->setVerticalSpacing(12);form->setHorizontalSpacing(16);layout->addWidget(setup);QSettings settings;
  host=new QLineEdit(settings.value("mail/host").toString(),setup);user=new QLineEdit(settings.value("mail/user").toString(),setup);password=new QLineEdit(setup);password->setEchoMode(QLineEdit::Password);folder=new QLineEdit(settings.value("mail/folder","INBOX").toString(),setup);
  form->addRow("IMAP host",host);form->addRow("Username",user);form->addRow("Password (not saved)",password);form->addRow("Folder",folder);
  connect(account,&QPushButton::clicked,this,[this]{setup->setVisible(!setup->isVisible());});status=new QLabel(this);status->setWordWrap(true);layout->addWidget(status);images=new QCheckBox("Load message images",this);images->hide();layout->addWidget(images);connect(images,&QCheckBox::toggled,this,[this]{displayBody();});
  auto *split=new QSplitter(this);layout->addWidget(split,1);list=new QListWidget(split);list->setWordWrap(true);list->setMaximumWidth(360);body=new PageContentBrowser(split);body->setFrameShape(QFrame::NoFrame);split->addWidget(list);split->addWidget(body);split->setStretchFactor(1,1);
  connect(list,&QListWidget::itemActivated,this,[this](QListWidgetItem *item){request(item->data(Qt::UserRole).toString());});connect(list,&QListWidget::itemClicked,this,[this](QListWidgetItem *item){request(item->data(Qt::UserRole).toString());});connect(body,&QTextBrowser::anchorClicked,this,[](const QUrl &url){if(mailWebUrl(url))QDesktopServices::openUrl(url);});
  timeout.setSingleShot(true);connect(&timeout,&QTimer::timeout,this,[this]{process.kill();status->setText("Mail request timed out.");});
  connect(&process,&QProcess::readyReadStandardOutput,this,[this]{if(process.bytesAvailable()>8*1024*1024)process.kill();});
  connect(&process,qOverload<int,QProcess::ExitStatus>(&QProcess::finished),this,[this](int code,QProcess::ExitStatus exit){timeout.stop();setup->setEnabled(true);refresh->setEnabled(true);const auto value=QJsonDocument::fromJson(process.readAllStandardOutput()).object();process.readAllStandardError();if(code!=0 || exit!=QProcess::NormalExit || value.isEmpty()){status->setText("Mail request failed.");return;}if(value.contains("error")){status->setText(value.value("error").toString());return;}setup->hide();status->clear();QSettings s;s.setValue("mail/host",host->text().trimmed());s.setValue("mail/user",user->text());s.setValue("mail/folder",folder->text());
   if(fetchingBody){currentHtml=value.value("html").toString();status->setText(value.value("subject").toString());{QSignalBlocker block(images);images->setChecked(false);}images->show();displayBody();}
   else{validity=value.value("validity").toString();listedAccount={host->text().trimmed(),user->text(),folder->text()};list->clear();body->clear();images->hide();currentHtml.clear();for(const auto &item:value.value("entries").toArray()){const auto entry=item.toObject();auto *row=new QListWidgetItem(entry.value("subject").toString()+"\n"+entry.value("from").toString()+"\n"+entry.value("date").toString(),list);row->setData(Qt::UserRole,entry.value("uid").toString());}if(list->count()==0)status->setText("No messages");}
  });
#ifdef AO3_WEBENGINE
  auto *webButton=new QPushButton("Webmail",this);setActionIcon(webButton,"link");bar->addWidget(webButton);connect(webButton,&QPushButton::clicked,this,[this]{openWebmail();});
#endif
 }
 ~MailWidget()override{process.kill();process.waitForFinished(1000);password->clear();}
#ifdef AO3_WEBENGINE
 void openWebmail(){
  if(webDialog){webDialog->raise();webDialog->activateWindow();return;}auto *dialog=new QDialog(this);webDialog=dialog;dialog->setAttribute(Qt::WA_DeleteOnClose);dialog->setWindowTitle("Webmail");dialog->resize(1000,760);auto *layout=new QVBoxLayout(dialog);auto *bar=new QHBoxLayout;layout->addLayout(bar);auto *url=new QLineEdit(QSettings().value("mail/url").toString(),dialog);url->setPlaceholderText("Webmail HTTPS address");bar->addWidget(url,1);auto *open=new QPushButton("Open",dialog);bar->addWidget(open);auto *clear=new QPushButton("Clear sign-in",dialog);bar->addWidget(clear);
  static QWebEngineProfile *profile=nullptr;if(!profile)profile=new QWebEngineProfile("mail",QCoreApplication::instance());const auto root=QStandardPaths::writableLocation(QStandardPaths::AppDataLocation)+"/mail-web";profile->setPersistentStoragePath(root);profile->setCachePath(root+"/cache");profile->setHttpCacheMaximumSize(16*1024*1024);profile->setPersistentCookiesPolicy(QWebEngineProfile::ForcePersistentCookies);
  auto *view=new QWebEngineView(dialog);auto *page=new MailWebPage(profile,view);view->setPage(page);view->settings()->setAttribute(QWebEngineSettings::LocalContentCanAccessFileUrls,false);view->settings()->setAttribute(QWebEngineSettings::LocalContentCanAccessRemoteUrls,false);view->settings()->setAttribute(QWebEngineSettings::AllowRunningInsecureContent,false);view->settings()->setAttribute(QWebEngineSettings::JavascriptCanOpenWindows,false);layout->addWidget(view,1);
  connect(page,&QWebEnginePage::urlChanged,dialog,[url](const QUrl &value){url->setText(value.toString());});connect(open,&QPushButton::clicked,dialog,[view,url]{const QUrl value(url->text().trimmed());if(mailWebUrl(value)){QSettings().setValue("mail/url",value.toString());view->load(value);}});connect(url,&QLineEdit::returnPressed,open,&QPushButton::click);
  connect(clear,&QPushButton::clicked,dialog,[dialog,profile,view]{if(QMessageBox::question(dialog,"Clear mail sign-in?","Remove mail cookies and cache from this device?")!=QMessageBox::Yes)return;view->stop();view->page()->runJavaScript("localStorage.clear();sessionStorage.clear()");profile->cookieStore()->deleteAllCookies();profile->clearHttpCache();view->setHtml("<p>Mail sign-in cleared.</p>");});if(mailWebUrl(QUrl(url->text())))view->load(QUrl(url->text()));dialog->show();
 }
#endif
};
