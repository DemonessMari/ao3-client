#pragma once
#include "flowlayout.h"
#include "localdraftimages.h"
#include <QFileDialog>
#include <QLabel>
#include "commentpage.h"
#include <QWidget>
#include <QTextEdit>
#include <QSignalBlocker>
#include <QLineEdit>
#include <QUrl>
#include <QKeySequence>
#include <QTextBlock>
#include <QTextFragment>
#include <QTextList>
#include <QStackedWidget>
#include <QComboBox>
#include <QPushButton>
#include <QVBoxLayout>
#include <QInputDialog>
#include <QMessageBox>
#include <functional>
#include <QTextImageFormat>
#include <QPainter>
#include <QFormLayout>
#include <QDialogButtonBox>
#include <QIntValidator>
#include <QMimeData>

namespace Authoring {
inline bool field(const QString &name){return name.endsWith("[content]") || name.endsWith("[summary]") || name.endsWith("[notes]") || name.endsWith("[endnotes]");}
inline bool imageUrl(const QString &value){const QUrl u(value);return LocalDraftImages::local(value) || value.size()<=8192 && !u.host().isEmpty() && QStringList{"http","https"}.contains(u.scheme()) && u.userInfo().isEmpty();}
inline bool supported(const QString &html){
    const QStringList tags={"p","br","div","span","b","strong","i","em","u","s","strike","del","sub","sup","blockquote","hr","img","h1","h2","h3","h4","h5","h6","ul","ol","li","a"};
    for(const auto &n:CommentHtml::nodes(html)){
        if(!tags.contains(n.tag) || (n.tag=="img" && !imageUrl(n.attrs.value("src"))))return false;
        for(auto i=n.attrs.cbegin();i!=n.attrs.cend();++i){
            if(n.tag=="a" && i.key()=="href")continue;
            if(n.tag=="img" && QStringList{"src","alt","width","height"}.contains(i.key())){if(i.key()=="src" && !imageUrl(i.value()))return false;if((i.key()=="width" || i.key()=="height") && (!QRegularExpression("^[0-9]{1,4}$").match(i.value()).hasMatch() || i.value().toInt()<1))return false;continue;}
            if(i.key()=="align" && QStringList{"p","div","h1","h2","h3","h4","h5","h6","li"}.contains(n.tag) && QStringList{"left","center","right","justify"}.contains(i.value()))continue;
            if(i.key()=="dir" && QStringList{"p","div","li","h1","h2","h3","h4","h5","h6"}.contains(n.tag) && QStringList{"ltr","rtl"}.contains(i.value()))continue;
            return false;
        }
    }return true;
}
class Document:public QTextDocument {
public:using QTextDocument::QTextDocument;
protected:QVariant loadResource(int type,const QUrl &url)override {
    if(type!=QTextDocument::ImageResource)return {};
    const auto local=LocalDraftImages::decode(url.toString());if(!local.isNull())return local.width()>260 || local.height()>360?local.scaled(260,360,Qt::KeepAspectRatio,Qt::SmoothTransformation):local;
    QImage placeholder(140,36,QImage::Format_ARGB32_Premultiplied);placeholder.fill(QColor("#eeeeee"));QPainter p(&placeholder);p.setPen(QColor("#444444"));p.drawRect(0,0,139,35);p.drawText(placeholder.rect(),Qt::AlignCenter,"Image");return placeholder;
}
};
inline QString html(const QTextDocument *document){
    QString out;QStringList lists;QList<bool> items;QList<const QTextList *> groups;
    auto closeList=[&]{if(items.last())out+="</li>";out+="</"+lists.takeLast()+">";items.removeLast();groups.removeLast();};
    auto closeAll=[&]{while(!lists.isEmpty())closeList();};
    for(auto b=document->begin();b.isValid();b=b.next()){
        auto *list=b.textList();
        if(list){const int depth=qBound(1,list->format().indent(),lists.size()+1);const auto listTag=list->format().style()==QTextListFormat::ListDecimal?QString("ol"):QString("ul");while(lists.size()>depth)closeList();if(lists.size()==depth && (lists.last()!=listTag || groups.last()!=list))closeList();if(lists.size()<depth){out+="<"+listTag+">";lists<<listTag;items<<false;groups<<list;}if(items.last())out+="</li>";items.last()=true;}
        else closeAll();
        const auto block=b.blockFormat();const int heading=block.headingLevel();const QString tag=list?"li":heading?"h"+QString::number(heading):"p";
        const int quote=qBound(0,block.property(QTextFormat::BlockQuoteLevel).toInt(),8);if(!list)for(int q=0;q<quote;++q)out+="<blockquote>";
        if(block.hasProperty(QTextFormat::BlockTrailingHorizontalRulerWidth)){out+="<hr>";for(int q=0;q<quote;++q)out+="</blockquote>";continue;}
        QString attrs;if(block.hasProperty(QTextFormat::BlockAlignment)){const auto align=block.alignment();attrs+=" align=\""+QString(align.testFlag(Qt::AlignHCenter)?"center":align.testFlag(Qt::AlignRight)?"right":align.testFlag(Qt::AlignJustify)?"justify":"left")+"\"";}
        if(block.hasProperty(QTextFormat::LayoutDirection))attrs+=" dir=\""+QString(block.layoutDirection()==Qt::RightToLeft?"rtl":"ltr")+"\"";
        out+="<"+tag+attrs+">";if(list)for(int q=0;q<quote;++q)out+="<blockquote>";
        for(auto it=b.begin();!it.atEnd();++it){const auto f=it.fragment();if(!f.isValid())continue;auto text=f.text().toHtmlEscaped().replace(QChar::LineSeparator,"<br>");const auto c=f.charFormat();
            if(c.isImageFormat()){const auto im=c.toImageFormat();text="<img src=\""+im.name().toHtmlEscaped()+"\" alt=\""+im.property(QTextFormat::ImageAltText).toString().toHtmlEscaped()+"\"";if(im.hasProperty(QTextFormat::ImageWidth))text+=" width=\""+QString::number(qRound(im.width()))+"\"";if(im.hasProperty(QTextFormat::ImageHeight))text+=" height=\""+QString::number(qRound(im.height()))+"\"";text+=">";if(c.isAnchor() && !c.anchorHref().isEmpty())text="<a href=\""+c.anchorHref().toHtmlEscaped()+"\">"+text+"</a>";out+=text;continue;}
            if(c.verticalAlignment()==QTextCharFormat::AlignSubScript)text="<sub>"+text+"</sub>";if(c.verticalAlignment()==QTextCharFormat::AlignSuperScript)text="<sup>"+text+"</sup>";
            if(c.fontStrikeOut())text="<s>"+text+"</s>";if(c.fontUnderline())text="<u>"+text+"</u>";if(c.fontItalic())text="<em>"+text+"</em>";if(c.fontWeight()>=QFont::Bold)text="<strong>"+text+"</strong>";
            if(c.isAnchor() && !c.anchorHref().isEmpty())text="<a href=\""+c.anchorHref().toHtmlEscaped()+"\">"+text+"</a>";out+=text;
        }
        if(b.text().isEmpty())out+="<br>";if(list){for(int q=0;q<quote;++q)out+="</blockquote>";}else{out+="</"+tag+">";for(int q=0;q<quote;++q)out+="</blockquote>";}
    }
    closeAll();return out;
}
}
class AuthoringVisualEdit final:public QTextEdit {
public:using QTextEdit::QTextEdit;
protected:void insertFromMimeData(const QMimeData *mime)override {
    if(mime->hasHtml() && mime->html().size()<=4*1024*1024){const auto source=mime->html();bool safe=true;
        for(const auto &n:CommentHtml::nodes(source))if(QStringList{"table","svg","math","iframe","object","embed","form","input","textarea","video","audio"}.contains(n.tag) || (n.tag=="img" && !Authoring::imageUrl(n.attrs.value("src"))))safe=false;
        if(safe){Authoring::Document document;document.setHtml(source);const auto html=Authoring::html(&document);if(Authoring::supported(html)){auto cursor=textCursor();cursor.beginEditBlock();const auto block=document.begin().blockFormat();if(!cursor.block().text().isEmpty() && (block.hasProperty(QTextFormat::BlockAlignment) || block.hasProperty(QTextFormat::LayoutDirection) || block.property(QTextFormat::BlockQuoteLevel).toInt()>0))cursor.insertBlock(block);cursor.insertHtml(html);cursor.endEditBlock();setTextCursor(cursor);return;}}
    }
    insertPlainText(mime->text());
}
};
class AuthoringEditor final:public QWidget {
public:
    QTextEdit *visual,*source;QComboBox *mode;std::function<void(const QString &)> changed;
    AuthoringEditor(const QString &value,const QString &name,QWidget *parent=nullptr,bool expanded=false):QWidget(parent){
        auto *layout=new QVBoxLayout(this);layout->setContentsMargins(0,0,0,0);layout->setSpacing(12);mode=new QComboBox(this);mode->addItems({"Visual","HTML"});mode->setAccessibleName("Editing mode");layout->addWidget(mode);
        auto *toolbar=new QWidget(this);auto *buttons=new FlowLayout(toolbar);buttons->setContentsMargins(0,0,0,0);buttons->setSpacing(12);layout->addWidget(toolbar);auto *stack=new QStackedWidget(this);visual=new AuthoringVisualEdit(stack);source=new QTextEdit(stack);source->setAcceptRichText(false);source->setPlainText(value);source->setObjectName("tool_"+name);source->setAccessibleName("HTML source");visual->setObjectName("visual_"+name);visual->setAccessibleName("Visual editor");visual->setAcceptRichText(false);visual->setDocument(new Authoring::Document(visual));visual->setHtml(Authoring::supported(value)?value:QString());stack->addWidget(visual);stack->addWidget(source);stack->setMinimumHeight(180);if(!expanded)stack->setMaximumHeight(360);layout->addWidget(stack,expanded?1:0);
        auto add=[&](const QString &label,auto action){auto *b=new QPushButton(label,toolbar);buttons->addWidget(b);b->setFocusPolicy(Qt::StrongFocus);if(label=="Bold")b->setShortcut(QKeySequence::Bold);if(label=="Italic")b->setShortcut(QKeySequence::Italic);if(label=="Underline")b->setShortcut(QKeySequence::Underline);if(label=="Undo")b->setShortcut(QKeySequence::Undo);if(label=="Redo")b->setShortcut(QKeySequence::Redo);connect(b,&QPushButton::clicked,this,action);};
        auto format=[this](int kind){auto c=visual->textCursor();if(!c.hasSelection())return;QTextCharFormat f;if(kind==0)f.setFontWeight(c.charFormat().fontWeight()>=QFont::Bold?QFont::Normal:QFont::Bold);if(kind==1)f.setFontItalic(!c.charFormat().fontItalic());if(kind==2)f.setFontUnderline(!c.charFormat().fontUnderline());if(kind==3)f.setFontStrikeOut(!c.charFormat().fontStrikeOut());c.mergeCharFormat(f);visual->setTextCursor(c);};
        add("Bold",[=]{format(0);});add("Italic",[=]{format(1);});add("Underline",[=]{format(2);});add("Strike",[=]{format(3);});
        for(const auto &entry:QList<QPair<QString,QTextCharFormat::VerticalAlignment>>{{"Subscript",QTextCharFormat::AlignSubScript},{"Superscript",QTextCharFormat::AlignSuperScript}})add(entry.first,[this,entry]{auto c=visual->textCursor();if(!c.hasSelection())return;QTextCharFormat f;f.setVerticalAlignment(c.charFormat().verticalAlignment()==entry.second?QTextCharFormat::AlignNormal:entry.second);c.mergeCharFormat(f);});
        add("Paragraph",[this]{auto c=visual->textCursor();const int end=c.selectionEnd();auto b=c.document()->findBlock(c.selectionStart());c.beginEditBlock();while(b.isValid() && b.position()<=end){const auto next=b.next();if(auto *list=b.textList())list->remove(b);QTextCursor at(b);auto f=at.blockFormat();f.setHeadingLevel(0);f.setIndent(0);at.setBlockFormat(f);if(!c.hasSelection() || next.position()>=end)break;b=next;}c.endEditBlock();});
        add("Heading",[this]{auto c=visual->textCursor();auto f=c.blockFormat();f.setHeadingLevel(f.headingLevel()?0:2);c.setBlockFormat(f);auto selected=c;if(!selected.hasSelection())selected.select(QTextCursor::BlockUnderCursor);QTextCharFormat size;size.setFontPointSize(visual->font().pointSizeF()*(f.headingLevel()?1.4:1.0));selected.mergeCharFormat(size);});
        auto list=[this](bool ordered){auto c=visual->textCursor();const auto style=ordered?QTextListFormat::ListDecimal:QTextListFormat::ListDisc;if(c.currentList() && c.currentList()->format().style()==style){const int end=c.selectionEnd();auto b=c.document()->findBlock(c.selectionStart());while(b.isValid() && b.position()<=end){auto next=b.next();if(auto *l=b.textList())l->remove(b);QTextCursor at(b);auto f=at.blockFormat();f.setIndent(0);at.setBlockFormat(f);if(!c.hasSelection() || next.position()>=end)break;b=next;}}else{QTextListFormat f;f.setStyle(style);c.createList(f);}};
        add("Bullets",[=]{list(false);});add("Numbered",[=]{list(true);});
        for(const auto &entry:QList<QPair<QString,int>>{{"Indent",1},{"Outdent",-1}})add(entry.first,[this,entry]{auto c=visual->textCursor();if(auto *list=c.currentList()){auto f=list->format();f.setIndent(qBound(1,f.indent()+entry.second,8));c.createList(f);}});
        add("Quote",[this]{auto c=visual->textCursor();auto f=c.blockFormat();f.setProperty(QTextFormat::BlockQuoteLevel,f.property(QTextFormat::BlockQuoteLevel).toInt()?0:1);f.setLeftMargin(f.property(QTextFormat::BlockQuoteLevel).toInt()?24:0);c.setBlockFormat(f);});
        add("Rule",[this]{visual->textCursor().insertHtml("<hr>");});
        for(const auto &entry:QList<QPair<QString,Qt::Alignment>>{{"Left",Qt::AlignLeft},{"Center",Qt::AlignHCenter},{"Right",Qt::AlignRight},{"Justify",Qt::AlignJustify}})add(entry.first,[this,entry]{auto c=visual->textCursor();auto f=c.blockFormat();f.setAlignment(entry.second);c.setBlockFormat(f);});
        for(const auto &entry:QList<QPair<QString,Qt::LayoutDirection>>{{"LTR",Qt::LeftToRight},{"RTL",Qt::RightToLeft}})add(entry.first,[this,entry]{auto c=visual->textCursor();auto f=c.blockFormat();f.setLayoutDirection(entry.second);c.setBlockFormat(f);});
        add("Image",[this]{
            QDialog dialog(this);dialog.setWindowTitle("Image");auto *layout=new QFormLayout(&dialog);auto *url=new QLineEdit(&dialog),*alt=new QLineEdit(&dialog),*width=new QLineEdit(&dialog),*height=new QLineEdit(&dialog);auto cursor=visual->textCursor();const auto prior=cursor.charFormat().toImageFormat();if(cursor.charFormat().isImageFormat()){url->setText(prior.name());alt->setText(prior.property(QTextFormat::ImageAltText).toString());if(prior.hasProperty(QTextFormat::ImageWidth))width->setText(QString::number(qRound(prior.width())));if(prior.hasProperty(QTextFormat::ImageHeight))height->setText(QString::number(qRound(prior.height())));if(!cursor.hasSelection())cursor.movePosition(QTextCursor::PreviousCharacter,QTextCursor::KeepAnchor);}
            width->setValidator(new QIntValidator(1,9999,width));height->setValidator(new QIntValidator(1,9999,height));QString localImage;if(LocalDraftImages::local(url->text())){localImage=url->text();url->clear();}auto *choose=new QPushButton("Choose local image",&dialog);auto *preview=new QLabel(&dialog);preview->setMaximumHeight(140);auto showImage=[&]{const auto image=LocalDraftImages::decode(localImage);preview->setPixmap(QPixmap::fromImage(image).scaled(280,140,Qt::KeepAspectRatio,Qt::SmoothTransformation));preview->setVisible(!image.isNull());};showImage();layout->addRow(choose);layout->addRow(preview);connect(choose,&QPushButton::clicked,&dialog,[&]{const auto path=QFileDialog::getOpenFileName(&dialog,"Choose local image",{},"Images (*.png *.jpg *.jpeg *.webp *.gif *.bmp *.avif *.heic *.heif *.tif *.tiff);;All files (*)");if(path.isEmpty())return;QString error;const auto value=LocalDraftImages::import(path,error);if(value.isEmpty()){QMessageBox::information(&dialog,"Image",error);return;}localImage=value;url->clear();showImage();});connect(url,&QLineEdit::textEdited,&dialog,[&]{localImage.clear();showImage();});layout->addRow("HTTPS URL",url);layout->addRow("Description",alt);layout->addRow("Width (optional)",width);layout->addRow("Height (optional)",height);auto *buttons=new QDialogButtonBox(QDialogButtonBox::Ok|QDialogButtonBox::Cancel,&dialog);layout->addRow(buttons);connect(buttons,&QDialogButtonBox::accepted,&dialog,&QDialog::accept);connect(buttons,&QDialogButtonBox::rejected,&dialog,&QDialog::reject);
            if(dialog.exec()!=QDialog::Accepted)return;const auto imageUrl=localImage.isEmpty()?url->text():localImage;if(!Authoring::imageUrl(imageUrl) || (!LocalDraftImages::local(imageUrl) && QUrl(imageUrl).scheme()!="https") || (!width->text().isEmpty() && !width->hasAcceptableInput()) || (!height->text().isEmpty() && !height->hasAcceptableInput())){QMessageBox::information(this,"Image","Enter a complete HTTPS image URL.");return;}
            if(current.size()+imageUrl.size()>6*1024*1024){QMessageBox::information(this,"Image","Draft is too large. Export it before adding more images.");return;}QTextImageFormat image;if(cursor.charFormat().isAnchor()){image.setAnchor(true);image.setAnchorHref(cursor.charFormat().anchorHref());}image.setName(imageUrl);image.setProperty(QTextFormat::ImageAltText,alt->text());if(!width->text().isEmpty())image.setWidth(width->text().toInt());if(!height->text().isEmpty())image.setHeight(height->text().toInt());cursor.insertImage(image);
        });
        add("Link",[this]{auto c=visual->textCursor();if(!c.hasSelection())return;bool ok=false;const auto url=QInputDialog::getText(this,"Link","HTTPS URL",QLineEdit::Normal,c.charFormat().anchorHref(),&ok);if(!ok)return;QUrl u(url);if(!url.isEmpty() && (u.scheme()!="https" || u.host().isEmpty() || !u.userInfo().isEmpty())){QMessageBox::information(this,"Link","Enter a complete HTTPS link.");return;}QTextCharFormat f;f.setAnchor(!url.isEmpty());f.setAnchorHref(url);c.mergeCharFormat(f);});
        add("Unlink",[this]{auto c=visual->textCursor();if(!c.hasSelection())c.select(QTextCursor::WordUnderCursor);QTextCharFormat f;f.setAnchor(false);f.setAnchorHref({});c.mergeCharFormat(f);});
        add("Paste",[this]{visual->paste();});
        add("Undo",[this]{visual->undo();});add("Redo",[this]{visual->redo();});
        const bool basic=Authoring::supported(value);mode->setCurrentIndex(basic?0:1);stack->setCurrentIndex(mode->currentIndex());toolbar->setVisible(basic);
        connect(mode,&QComboBox::currentIndexChanged,this,[=](int index){if(index==0){if(!Authoring::supported(source->toPlainText())){QMessageBox::information(this,"HTML formatting","This content uses formatting the visual editor cannot preserve. Keep editing it as HTML.");mode->setCurrentIndex(1);return;}QSignalBlocker guard(visual);visual->setHtml(source->toPlainText());}else{QSignalBlocker guard(source);source->setPlainText(current);}stack->setCurrentIndex(index);toolbar->setVisible(index==0);});
        current=value;connect(source,&QTextEdit::textChanged,this,[this]{if(mode->currentIndex()!=1)return;current=source->toPlainText();if(changed)changed(current);});connect(visual,&QTextEdit::textChanged,this,[this]{if(mode->currentIndex()!=0)return;current=Authoring::html(visual->document());if(changed)changed(current);});
    }
private:QString current;
};
