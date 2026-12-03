#pragma once
#include "readinglibrary.h"
#include "localdrafts.h"
#include "readabletheme.h"
#include <QDialog>
#include <QVBoxLayout>
#include <QPushButton>
#include <QLabel>
#include <QFileDialog>
#include <QMessageBox>
#include <QLocale>
#include <functional>

inline void showStorageDialog(QWidget *parent,const QString &owner,const std::function<void()> &clearCache,const std::function<void()> &discardEditor){
    QDialog dialog(parent);dialog.setWindowTitle("Storage");dialog.resize(500,340);applyReadableTheme(&dialog);auto *layout=new QVBoxLayout(&dialog);auto *summary=new QLabel(&dialog);summary->setWordWrap(true);layout->addWidget(summary);
    auto refresh=[summary]{const auto entries=ReadingLibrary().entries();qint64 count=0,bytes=0;for(const auto &value:entries){const auto entry=value.toObject();if(entry.value("offline").toBool()){++count;bytes+=qint64(entry.value("savedBytes").toDouble());}}summary->setText(QString("%1 offline works · %2\nLocal draft storage · %3").arg(count).arg(QLocale().formattedDataSize(bytes),QLocale().formattedDataSize(LocalDrafts::size())));};refresh();
    auto button=[&](const QString &title){auto *b=new QPushButton(title,&dialog);b->setMinimumHeight(36);layout->addWidget(b);return b;};
    QObject::connect(button("Clear profile picture cache"),&QPushButton::clicked,&dialog,[&]{clearCache();QMessageBox::information(&dialog,"Storage","Profile picture cache cleared.");});
    QObject::connect(button("Export local drafts"),&QPushButton::clicked,&dialog,[&]{const auto name=QFileDialog::getSaveFileName(&dialog,"Export local drafts",QStandardPaths::writableLocation(QStandardPaths::DownloadLocation)+"/ao3-local-drafts.json","JSON (*.json)");if(name.isEmpty())return;QJsonArray drafts;for(const auto &file:QDir(LocalDrafts::root()).entryList({"*.json"},QDir::Files)){QFile f(LocalDrafts::root()+"/"+file);if(!f.open(QIODevice::ReadOnly) || f.size()>8*1024*1024)continue;const auto record=QJsonDocument::fromJson(f.readAll()).object();if(record.value("owner").toString()!=owner)continue;QJsonObject fields;const auto source=record.value("fields").toObject();for(auto it=source.begin();it!=source.end();++it)if(LocalDrafts::field(it.key()))fields[it.key()]=it.value();drafts.append(QJsonObject{{"target",record.value("target")},{"fields",fields},{"uncertain",record.value("uncertain")}});}QSaveFile file(name);const auto bytes=QJsonDocument(QJsonObject{{"format","ao3-client-local-drafts"},{"version",1},{"drafts",drafts}}).toJson();if(!file.open(QIODevice::WriteOnly) || file.write(bytes)!=bytes.size() || !file.commit())QMessageBox::warning(&dialog,"Export failed","Could not save local drafts.");});
    auto *note=new QLabel("Unsent text is separate from library backups.",&dialog);note->setWordWrap(true);layout->addWidget(note);
    QObject::connect(button("Discard local drafts"),&QPushButton::clicked,&dialog,[&]{if(QMessageBox::question(&dialog,"Discard local drafts?","Delete this account’s locally saved unsent text? Export a copy first if needed. AO3 drafts are unaffected.")!=QMessageBox::Yes)return;discardEditor();for(const auto &name:QDir(LocalDrafts::root()).entryList({"*.json"},QDir::Files)){QFile file(LocalDrafts::root()+"/"+name);if(!file.open(QIODevice::ReadOnly))continue;const auto record=QJsonDocument::fromJson(file.readAll()).object();file.close();if(record.value("owner").toString()==owner && !file.remove())QMessageBox::warning(&dialog,"Storage","Could not remove a local draft.");}refresh();});
    QObject::connect(button("Remove all offline copies"),&QPushButton::clicked,&dialog,[&]{if(QMessageBox::question(&dialog,"Remove offline copies?","Remove all saved work text from this device? Favorites, bookmarks and reading positions are kept.")!=QMessageBox::Yes)return;for(const auto &value:ReadingLibrary().entries()){const auto entry=value.toObject();if(entry.value("offline").toBool() && !ReadingLibrary().removeOffline(ReadingLibrary::work(entry).id)){QMessageBox::warning(&dialog,"Storage","Could not remove an offline copy.");break;}}refresh();});
    QObject::connect(button("Close"),&QPushButton::clicked,&dialog,&QDialog::accept);dialog.exec();
}
