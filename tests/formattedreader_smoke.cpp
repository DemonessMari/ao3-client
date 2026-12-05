#include "formattedreader.h"
#include "formattedwork.h"
#include <QApplication>
#include <QDialog>
#include <QWebEngineView>
#include <QWebEnginePage>
#include <QTimer>
#include <QImage>
#include <QBuffer>
#include <QComboBox>
#include <QSpinBox>
#include <QTemporaryDir>
#include <QSettings>
#include <QTextStream>

int main(int argc,char **argv) {
    QCoreApplication::setAttribute(Qt::AA_ShareOpenGLContexts);QApplication app(argc,argv);
    QTemporaryDir settings;QSettings::setDefaultFormat(QSettings::IniFormat);QSettings::setPath(QSettings::IniFormat,QSettings::UserScope,settings.path());app.setOrganizationName("AO3Test");app.setApplicationName("FormattedReader");
    QSettings().setValue("reader/loadContentImages",false);
    Work work;work.id="12";work.title="Formatted reading check";
    WorkChapter chapter;chapter.title="Chapter one";chapter.text="A poem\nOne\nTwo\nCell one Cell two\nFootnote";
    chapter.html=staticReadingHtml("<h2>A poem</h2><p class='poem'>One<br>Two</p><table style='border:2px solid black'><tr><td>Cell one</td><td>Cell two</td></tr></table><p id='note'>Footnote</p><a href='#note'>Jump to note</a><img src='https://example.invalid/unsaved.png' alt='Unsaved illustration'><script>document.body.innerHTML='Unsafe'</script>");
    QImage sample(64,64,QImage::Format_RGB32);sample.fill(Qt::red);QByteArray png;QBuffer imageBuffer(&png);imageBuffer.open(QIODevice::WriteOnly);sample.save(&imageBuffer,"PNG");
    chapter.html.prepend("<img id='accessibility-image' width='64' height='64' src='data:image/png;base64,"+QString::fromLatin1(png.toBase64())+"'>");QSettings().setValue("accessibility/colors","red-green");
    chapter.html+="<div class=\"hidden\">"+QString(2100000,QChar('x'))+"</div>";
    chapter.workCss="#workskin .poem {background:#ff0000;color:#ffffff;white-space:pre-wrap;padding:20px}";
    int phase=0,expectedFontPixels=0;bool passed=false;QTimer timeout;timeout.setSingleShot(true);QObject::connect(&timeout,&QTimer::timeout,&app,[]{if(auto *dialog=qobject_cast<QDialog *>(QApplication::activeModalWidget()))dialog->reject();});timeout.start(20000);
    QTimer::singleShot(0,&app,[&]{
        auto *dialog=qobject_cast<QDialog *>(QApplication::activeModalWidget());if(!dialog)return;
        auto *view=dialog->findChild<QWebEngineView *>();if(!view){dialog->reject();return;}
        QObject::connect(view,&QWebEngineView::loadFinished,dialog,[&,view,dialog](bool ok){if(!ok){dialog->reject();return;}QTimer::singleShot(700,dialog,[&,view,dialog]{view->page()->toHtml([&,view,dialog](const QString &html){
            const auto image=view->grab().toImage();int red=0;for(int y=0;y<image.height();y+=3)for(int x=0;x<image.width();x+=3){const auto c=image.pixelColor(x,y);if(c.red()>200 && c.green()<80 && c.blue()<80)++red;}
            int separated=0;for(int y=0;y<image.height();++y)for(int x=0;x<image.width();++x){const auto c=image.pixelColor(x,y);if(c.red()>100 && c.red()<220 && c.green()>20 && c.green()<100 && c.blue()<30)++separated;}
            if(phase==0){passed=separated>100 && html.contains("Cell one") && html.contains("Cell two") && html.contains("Unsaved illustration") && !html.contains("<script") && !html.contains("https://example.invalid") && red>50;
            if(argc>1){image.save(QString::fromLocal8Bit(argv[1]));}
            if(!passed){dialog->reject();return;}phase=1;dialog->findChild<QComboBox *>()->setCurrentIndex(1);
            }else if(phase==1){passed=passed && html.contains("Second chapter") && !html.contains("Cell one");if(!passed){dialog->reject();return;}phase=2;auto *size=dialog->findChild<QSpinBox *>();const int target=size->value()<32?size->value()+1:31;expectedFontPixels=target*4/3;size->setValue(target);
            }else{passed=passed && html.contains("font:"+QString::number(expectedFontPixels)+"px");dialog->accept();}
        });});});
    });
    WorkChapter second;second.title="Two";second.text="Second chapter";second.html="<p>Second chapter</p>";
    const auto position=showFormattedReader(nullptr,work,{chapter,second},0);passed=passed && position.chapter==1;
    QTextStream(stdout)<<(passed?"Formatted reader renders isolated HTML, work skins and tables\n":"Formatted reader rendering failed\n");return passed?0:1;
}
