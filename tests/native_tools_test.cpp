#include "inboxstate.h"
#include "newsarticles.h"
#include "followingfeeds.h"
#include "mailwidget.h"
#include "pagecontent.h"
#include "localprofilepicture.h"
#include "commanddecoration.h"
#include "readinglibrary.h"
#include "localdrafts.h"
#include "requestcooldown.h"
#include "actionicon.h"
#include <QTemporaryDir>
#include <QUuid>
#include "nativetools.h"
#include "authoringeditor.h"
#include "formattedwork.h"
#include <QtTest>
#include <QFile>
#include <QClipboard>
class NativeToolsTest : public QObject {
 Q_OBJECT
 QString fixture(const QString &name){QFile f(QString(AO3_FIXTURE_DIR)+"/native-tools-"+name+".html");if(!f.open(QIODevice::ReadOnly))return {};return QString::fromUtf8(f.readAll());}
private slots:
 void localDraftImagesSurviveEditingExportAndRecovery(){
  QTemporaryDir directory;const auto path=directory.filePath("image.png");QImage sample(40,20,QImage::Format_ARGB32);sample.fill(Qt::red);QVERIFY(sample.save(path));QString error;const auto url=LocalDraftImages::import(path,error);QVERIFY2(!url.isEmpty(),qPrintable(error));QCOMPARE(LocalDraftImages::decode(url).pixelColor(0,0),QColor(Qt::red));
  const auto html="<p>Before</p><p><img src=\""+url+"\" alt=\"Art\" width=\"40\"></p><p>After</p>";QVERIFY(Authoring::supported(html));QVERIFY(LocalDraftImages::contains(html));AuthoringEditor editor(html,"writing");const auto decoded=editor.visual->document()->resource(QTextDocument::ImageResource,QUrl(url)).value<QImage>();QCOMPARE(decoded.pixelColor(0,0),QColor(Qt::red));const auto value=Authoring::html(editor.visual->document());QVERIFY(value.contains(url));QVERIFY(value.contains("Art"));QVERIFY(value.contains("Before"));QVERIFY(value.contains("After"));QVERIFY(!LocalDraftImages::local("data:image/svg+xml;base64,YQ=="));QVERIFY(LocalDraftImages::decode("data:image/png;base64,YQ==").isNull());
 }
 void inboxCountUsesServerTotalAndDetectsNewIds(){
  QCOMPARE(InboxState::count("My Inbox (1,200 comments, 1,004 unread)").value(),1004);QVERIFY(!InboxState::count("Inbox"));QVERIFY(!InboxState::fresh(-1,4,{}, {"a"}));QVERIFY(InboxState::fresh(4,4,{"a"},{"b"}));QVERIFY(!InboxState::fresh(4,3,{"a","b"},{"a"}));QVERIFY(!InboxState::fresh(4,0,{},{}));
 }
 void initTestCase(){QCoreApplication::setOrganizationName("AO3ClientTests");QCoreApplication::setApplicationName("ao3-native-tools-"+QUuid::createUuid().toString(QUuid::WithoutBraces));QStandardPaths::setTestModeEnabled(true);}
 void nativeContentPreservesArticleStructureAndBoundsImages(){
  const auto page=NativeTools::parse("<div id='main'><h2 class='heading'>News</h2><h2>Story</h2><p>Intro</p><img src='https://example.com/art.png'></div>","/admin_posts",{});
  QVERIFY(page.contentHtml.contains("<h2>Story</h2>"));QVERIFY(page.contentHtml.contains("art.png"));QVERIFY(!page.contentHtml.contains(">News<"));
  QImage sample(32,16,QImage::Format_ARGB32);sample.fill(Qt::red);QByteArray bytes;QBuffer output(&bytes);output.open(QIODevice::WriteOnly);QVERIFY(sample.save(&output,"PNG"));const auto url=QUrl("data:image/png;base64,"+QString::fromLatin1(bytes.toBase64()));PageContentBrowser content;content.resize(500,400);content.setContent("<h2>Heading</h2><p>A <b>bold</b> paragraph</p><img src='"+url.toString()+"'>",QUrl("https://archiveofourown.org/admin_posts/1"));QVERIFY(content.toPlainText().contains("Heading"));const auto decoded=content.document()->resource(QTextDocument::ImageResource,url).value<QImage>();QCOMPARE(decoded.size(),sample.size());QCOMPARE(decoded.pixelColor(0,0),QColor(Qt::red));
  QVERIFY(!publicContentAddress(QHostAddress("::")));QVERIFY(!publicContentAddress(QHostAddress("127.0.0.1")));QVERIFY(!publicContentAddress(QHostAddress("100.64.0.1")));QVERIFY(publicContentAddress(QHostAddress("8.8.8.8")));
 }

 void viewingManagingAndRestoringHaveDistinctSymbols(){
  for(const auto &pair:QList<QPair<QString,QString>>{{"Sepia","My works"},{"Author notes","My works"},{"Original formatting","Author notes"},{"View formatted preview","Original formatting"},{"Library","Collections"},{"Manage works","Assignments"},{"Challenge sign-ups","Edit profile"},{"Reset image adjustments","Refresh"}}){QVERIFY(commandIcon(pair.first)!=commandIcon(pair.second));QVERIFY(actionIcon(commandIcon(pair.first)).pixmap(32,32).toImage()!=actionIcon(commandIcon(pair.second)).pixmap(32,32).toImage());}
  QCOMPARE(commandIcon("Save export"),QString("download"));QCOMPARE(commandIcon("Show original"),QString("undo"));
 }

 void destructiveCommandsKeepTheirOperation(){
  for(const QString &label:QStringList{"Delete bookmark","Delete AO3 bookmark","Remove skin","Clear profile picture cache"})QCOMPARE(commandIcon(label),QString("delete"));
  for(const QString &label:QStringList{"Export skin","Export local drafts","Save full fic as text"})QCOMPARE(commandIcon(label),QString("download"));
 }

 void distinctControlIconsAndComboPaletteFollowTheirMeaning(){
  for(const auto &pair:QList<QPair<QString,QString>>{{"Image vision mode","Image adjustments"},{"Filters","Image adjustments"},{"Reading history","Mark for later"},{"Assignments","Claims"},{"Invitations","Inbox"}}){QVERIFY(commandIcon(pair.first)!=commandIcon(pair.second));QVERIFY(actionIcon(commandIcon(pair.first)).pixmap(32,32).toImage()!=actionIcon(commandIcon(pair.second)).pixmap(32,32).toImage());}
  QComboBox combo;combo.addItem("Left");setActionIcon(&combo,0,"align-left");const auto before=combo.itemIcon(0).pixmap(24,24).toImage();auto palette=combo.palette();palette.setColor(QPalette::ButtonText,Qt::red);combo.setPalette(palette);QVERIFY(before!=combo.itemIcon(0).pixmap(24,24).toImage());
 }
 void nativeAccountCommandsHaveIconsAndVisionModesKeepLegacyChoices(){
  for(const QString &label:QStringList{"Statistics","Gifts","Assignments","Claims","Challenge sign-ups","Invitations","Site and work skins","Change password","Tag sets and nominations","Co-creator requests"})QVERIFY2(!commandIcon(label).isEmpty(),qPrintable(label));
  QCOMPARE(imageColorOptions().size(),11);QCOMPARE(imageColorKey("red-green"),QString("deuteranomaly"));QCOMPARE(imageColorKey("blue-yellow"),QString("tritanomaly"));QSet<QString> filters;for(const QString &mode:QStringList{"protanomaly","protanopia","deuteranomaly","deuteranopia","tritanomaly","tritanopia"}){filters.insert(imageColorFilter(mode));QVERIFY(imageColorDefinitions().contains("id=\"ao3-"+mode+"\""));}QCOMPARE(filters.size(),6);
 }
 void localBookmarkMetadataAndPictureCropAreStable(){
  QTemporaryDir directory;ReadingLibrary library(directory.path());Work work;work.id="123";work.title="Work";QVERIFY(library.localBookmark(work,true,"Notes","comfort, long"));QVERIFY(library.saveOffline(work,{{"One","Text"}}));QCOMPARE(library.entries().first().toObject().value("localTags").toString(),QString("comfort, long"));QVERIFY(library.entries().first().toObject().value("localBookmark").toBool());
  QImage image(400,200,QImage::Format_ARGB32);image.fill(Qt::blue);PictureCropView crop(image);crop.zoom=2;crop.x=1;crop.y=0;QCOMPARE(crop.source(),QRect(300,0,100,100));QCOMPARE(crop.cropped().size(),QSize(256,256));
 }

 void localProfilePicturesPersistSeparatelyAndRejectBadImports(){
  QStandardPaths::setTestModeEnabled(true);QTemporaryDir dir;const auto owner="picture-test-"+QUuid::createUuid().toString();QImage source(400,200,QImage::Format_ARGB32);source.fill(Qt::green);const auto input=dir.filePath("image.png");QVERIFY(source.save(input));
  QVERIFY(LocalProfilePicture::save(owner,input));QCOMPARE(LocalProfilePicture::load(owner).size(),QSize(256,128));QVERIFY(LocalProfilePicture::load(owner+"other").isNull());QVERIFY(!LocalProfilePicture::save(owner,dir.filePath("missing.png")));QVERIFY(!LocalProfilePicture::load(owner).isNull());QVERIFY(LocalProfilePicture::remove(owner));QVERIFY(LocalProfilePicture::load(owner).isNull());
 }
 void offlineUpdatesKeepFavoritesAndRecordTheirSaveMetadata(){
  QTemporaryDir directory;QVERIFY(directory.isValid());ReadingLibrary library(directory.path());Work work;work.id="123";work.title="Saved work";QVERIFY(library.saveOffline(work,{{"One","Original"}}));QVERIFY(library.favorite(work.id,true));WorkChapter chapter{"One","Updated"};chapter.html="<p>Updated</p><img src='data:image/png;base64,abc'>";QVERIFY(library.saveOffline(work,{chapter,{"Two","New chapter"}}));const auto entry=library.entries().first().toObject();QVERIFY(entry.value("favorite").toBool());QVERIFY(entry.value("includesImages").toBool());QVERIFY(!entry.value("savedAt").toString().isEmpty());QVERIFY(entry.value("savedBytes").toDouble()>0);QCOMPARE(library.load(work.id).size(),2);
 }
 void localDraftRecoveryExcludesCredentialsAndKeepsPrivacyChoices(){
  QStandardPaths::setTestModeEnabled(true);const QString owner="draft-test-"+QUuid::createUuid().toString();const QString target="tools|/works/new";QString error;
  QVERIFY(LocalDrafts::save(owner,target,{{"work[title]",{"Private title"}},{"work[chapter_attributes][content]",{"Unsent 世界"}},{"work[restricted]",{"1"}},{"authenticity_token",{"SECRET"}},{"user[password]",{"PASSWORD"}}},true,&error));
  const auto saved=LocalDrafts::load(owner,target);QVERIFY(saved.value("uncertain").toBool());QVERIFY(saved.value("fields").toObject().contains("work[restricted]"));QVERIFY(!QJsonDocument(saved).toJson().contains("SECRET"));QVERIFY(!QJsonDocument(saved).toJson().contains("PASSWORD"));QVERIFY(LocalDrafts::load(owner+"other",target).isEmpty());
  QVERIFY(LocalDrafts::remove(owner,target));QVERIFY(LocalDrafts::load(owner,target).isEmpty());
 }
 void cooldownRespectsDeltaAndDateAndDoesNotSendBlockedRequests(){
  RequestCooldown state;state.observe(429,"90",0);QCOMPARE(state.remaining(89999),qint64(1));QCOMPARE(state.remaining(90000),qint64(0));state.observe(429,"Thu, 01 Jan 1970 00:03:00 GMT",90000);QCOMPARE(state.remaining(179999),qint64(1));
  auto shared=std::make_shared<RequestCooldown>();shared->until=QDateTime::currentMSecsSinceEpoch()+60000;RateLimitedNetworkManager network(shared,nullptr);auto *reply=network.get(QNetworkRequest(QUrl("https://archiveofourown.org/works/search")));QSignalSpy done(reply,&QNetworkReply::finished);QTRY_COMPARE(done.size(),1);QCOMPARE(reply->attribute(QNetworkRequest::HttpStatusCodeAttribute).toInt(),429);QVERIFY(reply->error()!=QNetworkReply::NoError);reply->deleteLater();
 }
 void actionIconsRemainVisibleAcrossStates(){
  const auto heart=actionIcon("favorite");QVERIFY(!heart.pixmap(QSize(24,24),QIcon::Normal,QIcon::On).isNull());QVERIFY(heart.pixmap(QSize(24,24),QIcon::Normal,QIcon::Off).toImage()!=heart.pixmap(QSize(24,24),QIcon::Normal,QIcon::On).toImage());QVERIFY(!actionIcon("download").pixmap(QSize(48,48)).isNull());
 }

 void opposingSubscriptionIconsAreDistinctAndUseTheControlPalette(){
  QPalette palette;palette.setColor(QPalette::Active,QPalette::ButtonText,QColor("#eeddcc"));palette.setColor(QPalette::Disabled,QPalette::ButtonText,QColor("#887766"));
  auto render=[&](const QString &kind,QIcon::Mode mode=QIcon::Normal){return actionIcon(kind,palette).pixmap(QSize(48,48),mode).toImage();};
  const auto on=render("subscribe"),off=render("unsubscribe");QVERIFY(on!=off);QVERIFY(render("bookmark")!=render("bookmark-online"));
  for(const QString &kind:QStringList{"subscribe","unsubscribe","warning","clock","check","bookmark-online","comments","speech","fullscreen"}){const auto image=render(kind);int ink=0;bool foreground=false;for(int y=0;y<image.height();++y)for(int x=0;x<image.width();++x){const auto color=image.pixelColor(x,y);if(color.alpha()>0)++ink;if(color.alpha()==255 && color.name()=="#eeddcc")foreground=true;}QVERIFY2(ink>30,qPrintable(kind));QVERIFY2(foreground,qPrintable(kind));QVERIFY(image!=render(kind,QIcon::Disabled));}
 }
 void visualAuthoringPreservesDraftsAndExportsSemanticHtml(){
  const QString original="<p>A <strong>bold &amp; safe</strong> word</p><ol><li>First</li><li>Second</li></ol>";AuthoringEditor editor(original,"work[chapter_attributes][content]");QString draft=original;editor.changed=[&](const QString &s){draft=s;};QCOMPARE(editor.mode->currentIndex(),0);QCOMPARE(draft,original);
  editor.mode->setCurrentIndex(1);QCOMPARE(editor.source->toPlainText(),original);editor.mode->setCurrentIndex(0);QCOMPARE(draft,original);
  auto cursor=editor.visual->textCursor();cursor.setPosition(0);cursor.setPosition(1,QTextCursor::KeepAnchor);editor.visual->setTextCursor(cursor);for(auto *b:editor.findChildren<QPushButton *>())if(b->text()=="Italic")b->click();QVERIFY(draft.contains("<em>A</em>"));QVERIFY(draft.contains("<strong>bold &amp; safe</strong>"));QVERIFY(draft.contains("<ol>"));QVERIFY(draft.contains("<li>First</li>"));QVERIFY(!draft.contains("style="));if(qEnvironmentVariableIsSet("AO3_CAPTURE_TOOLS")){editor.resize(760,460);editor.show();QTest::qWait(30);editor.grab().save("/tmp/ao3-rich-desktop.png");}editor.visual->undo();QCOMPARE(editor.visual->toPlainText().left(1),QString("A"));
  const QString complex="<table><tr><td>Keep</td></tr></table>";AuthoringEditor custom(complex,"work[summary]");QCOMPARE(custom.mode->currentIndex(),1);QCOMPARE(custom.source->toPlainText(),complex);QVERIFY(!Authoring::supported("<p style='color:red'>Keep</p>"));QVERIFY(Authoring::supported("<ul><li>A<ul><li>B</li></ul></li></ul>"));
 }
 void extendedVisualFormattingRoundTripsWithoutFetchingImages(){
  QFile f(QString(AO3_FIXTURE_DIR)+"/authoring-extended.html");QVERIFY(f.open(QIODevice::ReadOnly));const auto original=QString::fromUtf8(f.readAll());QVERIFY(Authoring::supported(original));AuthoringEditor editor(original,"chapter[content]");QCOMPARE(editor.mode->currentIndex(),0);
  const auto html=Authoring::html(editor.visual->document());
  QVERIFY(html.contains("<blockquote>"));QVERIFY(html.contains("align=\"center\""));QVERIFY(html.contains("dir=\"rtl\""));QVERIFY(html.contains("<hr>"));QVERIFY(html.contains("alt=\"A &amp; B\""));QVERIFY(html.contains("width=\"320\""));QVERIFY(html.contains("<ul><li>Outer<ul><li>Inner</li></ul></li><li>Last</li></ul>"));QVERIFY(html.contains("<sub>2</sub>"));QVERIFY(html.contains("<sup>2</sup>"));
  Authoring::Document copy;copy.setHtml(html);QCOMPARE(Authoring::html(&copy),html);
  QVERIFY(!Authoring::supported("<img src='file:///etc/passwd'>"));QVERIFY(!Authoring::supported("<img src='https://example.org/a' onerror='alert(1)'>"));
  if(qEnvironmentVariableIsSet("AO3_CAPTURE_TOOLS")){editor.resize(760,560);editor.show();QTest::qWait(40);editor.grab().save("/tmp/ao3-rich-extended-desktop.png");}
 }
 void formattedClipboardPasteKeepsSupportedMarkupAndUndo(){
  AuthoringEditor editor("<p>Before</p>","chapter[content]");QString draft;editor.changed=[&](const QString &v){draft=v;};auto *mime=new QMimeData;mime->setHtml("<p style='text-align:center'><b>Bold</b> <img src='https://example.org/p.png' alt='Picture'></p>");mime->setText("Bold Picture");QApplication::clipboard()->setMimeData(mime);editor.visual->moveCursor(QTextCursor::End);editor.visual->paste();QVERIFY(draft.contains("<strong>Bold</strong>"));QVERIFY(draft.contains("align=\"center\""));QVERIFY(draft.contains("alt=\"Picture\""));editor.visual->undo();QCOMPARE(editor.visual->toPlainText(),QString("Before"));
  auto *table=new QMimeData;table->setHtml("<table><tr><td>A</td><td>B</td></tr></table>");table->setText("A B");QApplication::clipboard()->setMimeData(table);editor.visual->paste();QVERIFY(!draft.contains("<table"));QVERIFY(editor.visual->toPlainText().contains("A B"));
 }
 void publicHelpFormsAreScopedAndUseFreshTokens(){
  const auto html=fixture("contact");const auto p=NativeTools::parse(html,"/support",{});QVERIFY(p.error.isEmpty());QCOMPARE(p.forms.size(),1);QCOMPARE(p.forms.first().action,QString("/feedbacks"));QVERIFY(p.links.contains(qMakePair(QString("posting help"),QString("/faq/posting-and-editing"))));
  QString error;const auto fields=NativeTools::prepare(p.forms.first(),NativeTools::parse(QString(html).replace("contact-token","fresh-token"),"/support",{}),{{"feedback[comment]",{"Local test only"}}},p.forms.first().submits.first(),error);QVERIFY2(error.isEmpty(),qPrintable(error));QCOMPARE(fields.value("authenticity_token"),QStringList{"fresh-token"});
  const auto forged=QString(html).replace("<input type=\"hidden\" name=\"feedback[referer]\"", "<input type='hidden' name='_method' value='delete'><input type=\"hidden\" name=\"feedback[referer]\"");QVERIFY(NativeTools::parse(forged,"/support",{}).forms.isEmpty());QVERIFY(!NativeTools::guestContact("/works/new","/feedbacks"));QVERIFY(!NativeTools::guestContact("/support","/works"));QVERIFY(!NativeTools::guestContact("/support","/feedbacks?_method=delete"));
 }
 void visualEditorKeyboardFormattingKeepsTheSelection(){
  AuthoringEditor editor("<p>Keyboard</p>","chapter[content]");QString draft;editor.changed=[&](const QString &s){draft=s;};editor.resize(700,400);editor.show();editor.activateWindow();editor.visual->setFocus();QTest::qWait(40);auto cursor=editor.visual->textCursor();cursor.select(QTextCursor::Document);editor.visual->setTextCursor(cursor);QTest::keyClick(editor.visual,Qt::Key_B,Qt::ControlModifier);QTRY_VERIFY(draft.contains("<strong>Keyboard</strong>"));
 }
 void publishingKeepsActionsAndTextSeparate(){
  const auto html=fixture("work");const auto page=NativeTools::parse(html,"/works/new","Writer");QVERIFY(page.error.isEmpty());QCOMPARE(page.forms.size(),1);const auto f=page.forms.first();QCOMPARE(f.submits.size(),3);QCOMPARE(f.fields.size(),5);QVERIFY(f.fields[1].values.first().contains("<form action='/works/666'"));QCOMPARE(page.links.size(),1);QVERIFY(page.links.first().second.endsWith("/drafts"));
  auto fresh=NativeTools::parse(QString(html).replace("work+token","fresh+token"),"/works/new","Writer");QString error;const auto fields=NativeTools::prepare(f,fresh,{{"work[title]",{"New title"}},{"work[archive_warning_ids][]",{"14","17"}}},f.submits[0],error);QVERIFY2(error.isEmpty(),qPrintable(error));QCOMPARE(fields.value("authenticity_token"),QStringList{"fresh+token"});QVERIFY(fields.contains("save_button"));QVERIFY(!fields.contains("post_button"));QCOMPARE(fields.value("work[archive_warning_ids][]").size(),2);
  fresh=NativeTools::parse(QString(html).replace("Original","Changed elsewhere"),"/works/new","Writer");NativeTools::prepare(f,fresh,{},f.submits[0],error);QVERIFY(!error.isEmpty());
 }
 void previewUsesFreshAuthorityWithoutDroppingUnsavedContent(){
  const auto edit=QString(fixture("work")).replace("action=\"/works\"","action=\"/works/42\"").replace("<fieldset>","<input name='_method' type='hidden' value='patch'><fieldset>");
  const auto original=NativeTools::parse(edit,"/works/42/edit","Writer").forms.first();auto preview=NativeTools::continued(NativeTools::parse(fixture("preview"),"/works/42","Writer"),original,"/works/42");QCOMPARE(preview.forms.size(),1);QVERIFY(preview.text.contains("Preview text"));QVERIFY(preview.previewHtml.contains("Preview text"));QVERIFY(!preview.previewHtml.contains("<form"));QCOMPARE(preview.forms.first().source,QString("/works/42/edit"));QString error;
  const auto fields=NativeTools::prepare(preview.forms.first(),NativeTools::parse(QString(edit).replace("work+token","fresh"),"/works/42/edit","Writer"),{},preview.forms.first().submits.last(),error);QVERIFY2(error.isEmpty(),qPrintable(error));QCOMPARE(fields.value("work[title]"),QStringList{"New title"});QCOMPARE(fields.value("authenticity_token"),QStringList{"fresh"});QVERIFY(fields.value("work[chapter_attributes][content]").first().contains("Changed story"));
 }
 void bulkTransitionsRecheckTheOriginalSelectionAndGlobalToken(){
  const auto html=fixture("bulk");const auto initial=NativeTools::parse(html,"/users/Writer/works/show_multiple","Writer").forms.first();auto next=html;next.replace("/works/edit_multiple","/works/update_multiple");next.replace("name=\"work_ids[]\" type=\"checkbox\"","name=\"work_ids[]\" type=\"hidden\"");next.replace("value=\"Edit\"","value=\"Update\"");
  const auto page=NativeTools::continued(NativeTools::parse(next,initial.action,"Writer"),initial,initial.action);QCOMPARE(page.forms.first().source,initial.source);QString error;const auto fields=NativeTools::prepare(page.forms.first(),NativeTools::parse(QString(html).replace("global+token","fresh+global"),initial.source,"Writer"),{},page.forms.first().submits.first(),error);QVERIFY2(error.isEmpty(),qPrintable(error));QCOMPARE(fields.value("authenticity_token"),QStringList{"fresh+global"});QCOMPARE(fields.value("work_ids[]"),QStringList({"42","43"}));
 }
 void accountFilesAndDestructiveActionsStayBounded(){
  const auto p=NativeTools::parse(fixture("account"),"/users/Writer/change_password","Writer");QVERIFY(p.error.isEmpty());QCOMPARE(p.forms.size(),3);QCOMPARE(p.forms[0].fields.first().type,QString("password"));QVERIFY(p.forms[0].fields.first().values.first().isEmpty());QVERIFY(!p.forms[0].checkpoint.contains("password_check"));QCOMPARE(p.forms[2].fixed.value("_method"),QStringList{"delete"});QVERIFY(p.forms[2].action.endsWith("/Other"));
  QString error;auto file=NativeTools::upload("pseud[icon]","bad\r\nname.png",QByteArray::fromHex("89504e470d0a1a0a"),error);QVERIFY(error.isEmpty());QVERIFY(!file.filename.contains('\r'));NativeTools::upload("pseud[icon]","file.exe","MZbad",error);QVERIFY(!error.isEmpty());
  QVERIFY(NativeTools::route("https://archiveofourown.org@evil.example/works/new","Writer").isEmpty());QVERIFY(NativeTools::route("/users/Other/change_password","Writer").isEmpty());QVERIFY(NativeTools::parse(fixture("account"),"/users/Writer/change_password","Other").forms.isEmpty());QVERIFY(!NativeTools::fieldAllowed("user[admin]"));
 }
 void privateExportMetadataIsBoundedAndKeepsBytes(){
  QString error;const QByteArray bytes("Name,Words\nExample,123\n");const auto file=NativeTools::download("/users/Writer/stats.csv","text/csv","attachment; filename*=UTF-8''..%2Freport%2Btest.csv",bytes,error);QVERIFY(error.isEmpty());QCOMPARE(file.filename,QString("report_test.csv"));QCOMPARE(file.bytes,bytes);QCOMPARE(file.mime,QString("text/csv"));
  QVERIFY(!NativeTools::route("/users/Writer/signups.xls","Writer").isEmpty());QVERIFY(NativeTools::route("/users/Other/signups.xls","Writer").isEmpty());NativeTools::download("/collections/Event/signups.xls","text/html","",QByteArray("<html>Maintenance</html>"),error);QVERIFY(!error.isEmpty());
  ToolPage page;page.download=file;QVERIFY(NativeTools::memoryCost(page,{}, {})>=bytes.size());
 }
 void nativeNewsCommentsRequireTheOfferedGuestOrAccountForm(){
  const auto html=fixture("news-comment");const auto page=NativeTools::parse(html,"/admin_posts/42",{});QCOMPARE(page.forms.size(),1);QString error;const auto fields=NativeTools::prepare(page.forms.first(),NativeTools::parse(QString(html).replace("comment-token","fresh-comment-token"),page.source,{}),{{"comment[name]",{"Guest"}},{"comment[email]",{"guest@example.org"}},{"comment[comment_content]",{"Local fixture only"}}},page.forms.first().submits.first(),error);QVERIFY2(error.isEmpty(),qPrintable(error));QCOMPARE(fields.value("comment[commentable_type]"),QStringList{"AdminPost"});
  const auto signedIn=QString(html).replace("href=\"/users/login\"", "href=\"/users/logout\"");QVERIFY(NativeTools::parse(signedIn,page.source,{}).forms.isEmpty());
 }
 void nativeNewsFeedsAndContextHelpAreReadable(){
  QFile f(QString(AO3_FIXTURE_DIR)+"/native-tools-news.rss");QVERIFY(f.open(QIODevice::ReadOnly));const auto page=NativeTools::parse(QString::fromUtf8(f.readAll()),"/admin_posts.rss",{});QVERIFY(page.error.isEmpty());QVERIFY(page.feed);QCOMPARE(page.title,QString("AO3 News"));QCOMPARE(page.links.size(),1);QCOMPARE(page.links.first().second,QString("/admin_posts/42"));QVERIFY(page.text.contains("News & notes"));
  const auto help=NativeTools::parse("<a href='/users/login'>Log in</a><div id='main'><h4>Work languages</h4><p><a href='/support'>Contact Support</a></p></div>","/help/works_languages",{});QVERIFY(help.error.isEmpty());QCOMPARE(help.title,QString("Work languages"));QVERIFY(help.links.contains(qMakePair(QString("Contact Support"),QString("/support"))));
 }
 void feedsAndOptInMediaRemainPassive(){
  QFile file(QString(AO3_FIXTURE_DIR)+"/native-tools-feed.atom");QVERIFY(file.open(QIODevice::ReadOnly));const auto feed=NativeTools::parse(QString::fromUtf8(file.readAll()),"/tags/Friends/feed.atom","Writer");QVERIFY(feed.error.isEmpty());QVERIFY(feed.feed);QCOMPARE(feed.links.size(),1);QCOMPARE(feed.links.first().second,QString("/works/42"));QVERIFY(feed.text.contains("Summary & notes"));
  const auto html=staticReadingHtml("<p>img-src data:;</p><audio src='https://media.example/a.mp3' autoplay></audio><video><source src='https://media.example/v.mp4'></video><iframe src='https://player.example/embed'></iframe><script>bad()</script>");QVERIFY(html.contains("<audio"));QVERIFY(!html.contains("autoplay"));QVERIFY(!html.contains("<iframe"));QVERIFY(html.contains("Open embedded player"));QVERIFY(readingEmbedTargets(html).contains(QUrl("https://player.example/embed")));QVERIFY(readingEmbedTargets("<a data-ao3-embed='1' href='https://archiveofourown.org/users/Writer'>Not a player</a>").isEmpty());
  const auto offline=formattedDocument(html,{},"#ffffff","#000000");QVERIFY(!offline.contains("<audio"));QVERIFY(offline.contains("Audio/video requires external content."));
  const auto online=formattedDocument(html,".a{background:url(/images/a.png)}","#ffffff","#000000",18,1.6,24,true,{},"serif",true);QVERIFY(online.contains("media-src data: https:"));QVERIFY(online.contains("frame-src 'none'"));QVERIFY(!online.contains("<script"));QVERIFY(online.contains("<p>img-src data:;</p>"));QVERIFY(online.contains("https://archiveofourown.org/images/a.png"));
 }
 void nestedSectionDataDoesNotRunScripts(){
  const auto html=fixture("sections");const auto original=NativeTools::parse(html,"/skins/7/edit","Writer").forms.first();QCOMPARE(original.sections.size(),1);QString error;const auto added=NativeTools::addSection(original,original.sections.first().key,"Writer",error);QVERIFY2(error.isEmpty(),qPrintable(error));QCOMPARE(added.fields.size(),3);QCOMPARE(added.addedSections,1);QCOMPARE(added.checkpoint,original.checkpoint);QString child,remove;for(const auto &field:added.fields){if(field.name.endsWith("[parent_skin_title]"))child=field.name;if(field.name.endsWith("[_destroy]")){remove=field.name;QCOMPARE(field.type,QString("check"));}}
  const auto values=NativeTools::prepare(added,NativeTools::parse(QString(html).replace("skin+token","fresh+token"),"/skins/7/edit","Writer"),{{child,{"Parent"}},{remove,{"1"}}},added.submits.first(),error);QVERIFY2(error.isEmpty(),qPrintable(error));QCOMPARE(values.value(child),QStringList{"Parent"});QCOMPARE(values.value(remove),QStringList{"1"});
  auto hostile=html;hostile.replace("; return false;","; execute_unknown(); return false;");QVERIFY(NativeTools::parse(hostile,"/skins/7/edit","Writer").forms.first().sections.isEmpty());
 }
 void collectionRoleAndAssignmentControlsRemainServerAuthoritative(){
  const auto html=fixture("role-management");const auto page=NativeTools::parse(html,"/collections/Event/participants","Writer");QCOMPARE(page.forms.size(),2);QString error;
  const auto role=NativeTools::prepare(page.forms.first(),NativeTools::parse(QString(html).replace("role-token","fresh-role-token"),page.source,"Writer"),{{"collection_participant[participant_role]",{"Moderator"}}},page.forms.first().submits.first(),error);QVERIFY2(error.isEmpty(),qPrintable(error));QCOMPARE(role.value("_method"),QStringList{"patch"});QCOMPARE(role.value("collection_participant[participant_role]"),QStringList{"Moderator"});
  NativeTools::prepare(page.forms.first(),page,{{"collection_participant[participant_role]",{"Owner"}}},page.forms.first().submits.first(),error);QVERIFY(!error.isEmpty());
  error.clear();const auto bulk=NativeTools::prepare(page.forms.last(),page,{{"approve_7",{"1"}},{"default_8",{"1"}}},page.forms.last().submits.first(),error);QVERIFY2(error.isEmpty(),qPrintable(error));QCOMPARE(bulk.value("approve_7"),QStringList{"1"});QVERIFY(page.links.contains(qMakePair(QString("Purge assignments"),QString("/collections/Event/assignments/confirm_purge"))));QVERIFY(NativeTools::parse(html,page.source,{}).forms.isEmpty());
 }
 void challengeNoScriptControlsAndGuestBrowsing(){
  const auto p=NativeTools::parse(fixture("challenge"),"/collections/Event/signups/new","Writer");QCOMPARE(p.forms.size(),2);QCOMPARE(p.forms.first().method,QString("get"));QVERIFY(p.forms.last().fields[1].name.contains("[requests_attributes][0]"));QCOMPARE(p.forms.last().fields.last().type,QString("choice"));QCOMPARE(NativeTools::parse(fixture("challenge"),"/collections/Event/signups/new",{}).forms.size(),1);
 }
 void followingFeedsAndMailUrlsAreBounded(){
  QCOMPARE(followingFeedPath("https://archiveofourown.org/tags/World/feed.atom"),QString("/tags/World/feed.atom"));QVERIFY(followingFeedPath("https://evil.example/tags/World/feed").isEmpty());QVERIFY(followingFeedPath("/users/Writer/inbox").isEmpty());
  const auto entries=parseFollowingFeed("<feed xmlns='http://www.w3.org/2005/Atom'><entry><title>Updated</title><updated>2026-12-05T12:00:00Z</updated><link href='https://archiveofourown.org/works/123'/></entry><entry><title>External</title><link href='https://evil.example/works/4'/></entry></feed>","/tags/World/feed");QCOMPARE(entries.size(),1);QCOMPARE(entries.first().toObject().value("target").toString(),QString("/works/123"));QVERIFY(mailWebUrl(QUrl("https://mail.example.org/")));QVERIFY(!mailWebUrl(QUrl("file:///etc/passwd")));QVERIFY(!mailWebUrl(QUrl("https://user:pass@mail.example.org/")));
 }
 void nativeImageAdjustmentsApplyToPixels(){
  QSettings settings;const auto before=settings.value("accessibility/colors");const auto contrast=settings.value("accessibility/contrast"),brightness=settings.value("accessibility/brightness");settings.setValue("accessibility/contrast",100);settings.setValue("accessibility/brightness",100);QImage source(1,1,QImage::Format_ARGB32);source.fill(Qt::red);settings.setValue("accessibility/colors","invert");const auto result=adjustedContentImage(source);if(before.isValid())settings.setValue("accessibility/colors",before);else settings.remove("accessibility/colors");if(contrast.isValid())settings.setValue("accessibility/contrast",contrast);else settings.remove("accessibility/contrast");if(brightness.isValid())settings.setValue("accessibility/brightness",brightness);else settings.remove("accessibility/brightness");QCOMPARE(result.pixelColor(0,0),QColor(Qt::cyan));
 }

 void newsArticlesHaveBoundariesAndPagination(){
  QFile file(QStringLiteral(AO3_FIXTURE_DIR "/news-index.html"));QVERIFY(file.open(QIODevice::ReadOnly));const auto page=NativeTools::parse(QString::fromUtf8(file.readAll()),"/admin_posts",{});const auto posts=newsArticles(page.contentHtml);QCOMPARE(posts.size(),2);QCOMPARE(posts.first().title,QString("Story heading"));QCOMPARE(posts.first().date,QString("5 Dec 2026"));QVERIFY(posts.first().excerpt.size()<=281);const auto preview=newsPreviewHtml(page);QVERIFY(preview.contains("<hr>"));QVERIFY(!preview.contains("FULL_BODY_SENTINEL"));QCOMPARE(newsPageLinks(page).second,QString("/admin_posts?page=2"));auto second=page;second.source="/admin_posts?page=2";QCOMPARE(newsPageLinks(second).first,QString("/admin_posts?page=1"));QCOMPARE(newsPageLinks(second).second,QString("/admin_posts?page=3"));for(int i=second.links.size()-1;i>=0;--i)if(second.links[i].second=="/admin_posts?page=1")second.links.removeAt(i);second.links.prepend({"News","/admin_posts"});QCOMPARE(newsPageLinks(second).first,QString("/admin_posts"));QVERIFY(newsPreviewHtml(second).contains("&nbsp;&nbsp;&nbsp;&nbsp;"));
 }

};
QTEST_MAIN(NativeToolsTest)
#include "native_tools_test.moc"
