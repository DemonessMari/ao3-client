#pragma once
#include <QCryptographicHash>
#include <QStandardPaths>
#include <QDir>
#include <QFile>
#include <QSaveFile>
#include <QJsonDocument>
#include <QJsonObject>
#include <QJsonArray>
#include <QRegularExpression>
#include <QDateTime>

namespace LocalDrafts {
inline bool field(const QString &name){return QRegularExpression("^(?:work|chapter|comment|collection|series)(?:\\[[A-Za-z0-9_]+\\])*\\[(?:title|content|summary|notes|endnotes|description|rating_string|archive_warning_ids|category_ids|fandom_string|relationship_string|character_string|freeform_string|tag_string|restricted|anonymous|unrevealed|hidden|moderated|language_id|pseud_ids|pseud_id|complete|expected_number_of_chapters)\\](?:\\[\\])?$").match(name).hasMatch();}
inline QString root(){return QStandardPaths::writableLocation(QStandardPaths::AppDataLocation)+"/drafts";}
inline QString path(const QString &owner,const QString &target){return root()+"/"+QString::fromLatin1(QCryptographicHash::hash((owner+QChar(0)+target).toUtf8(),QCryptographicHash::Sha256).toHex())+".json";}
inline QJsonObject load(const QString &owner,const QString &target,QString *error=nullptr){
    QFile file(path(owner,target));if(!file.exists())return {};
    if(!file.open(QIODevice::ReadOnly) || file.size()>8*1024*1024){if(error)*error="Could not read the saved draft.";return {};}
    QJsonParseError parse;const auto document=QJsonDocument::fromJson(file.readAll(),&parse);file.close();const auto object=document.object();
    if(parse.error!=QJsonParseError::NoError || object.value("owner").toString()!=owner || object.value("target").toString()!=target){file.rename(file.fileName()+".corrupt-"+QString::number(QDateTime::currentMSecsSinceEpoch()));if(error)*error="A damaged draft was preserved separately.";return {};}
    return object;
}
inline bool remove(const QString &owner,const QString &target){const auto name=path(owner,target);return !QFile::exists(name) || QFile::remove(name);}
inline qint64 size(){qint64 bytes=0;for(const auto &file:QDir(root()).entryInfoList({"*.json"},QDir::Files))bytes+=file.size();return bytes;}
inline bool save(const QString &owner,const QString &target,const QMap<QString,QStringList> &fields,bool uncertain,QString *error=nullptr){
    QJsonObject safe;bool nonempty=false;for(auto it=fields.cbegin();it!=fields.cend();++it)if(field(it.key())){safe[it.key()]=QJsonArray::fromStringList(it.value());for(const auto &value:it.value())nonempty |= !value.trimmed().isEmpty();}
    if(!nonempty)return remove(owner,target);
    const auto bytes=QJsonDocument(QJsonObject{{"owner",owner},{"target",target},{"fields",safe},{"uncertain",uncertain}}).toJson(QJsonDocument::Compact);const auto name=path(owner,target);
    if(bytes.size()>8*1024*1024 || size()-QFileInfo(name).size()+bytes.size()>32*1024*1024){if(error)*error="Draft recovery storage is full. Save a separate copy or discard an older draft.";return false;}
    if(!QDir().mkpath(root())){if(error)*error="Could not create draft recovery storage.";return false;}
    QFile::setPermissions(root(),QFile::ReadOwner|QFile::WriteOwner|QFile::ExeOwner);QSaveFile file(name);
    if(!file.open(QIODevice::WriteOnly)){if(error)*error="Could not save local draft.";return false;}file.setPermissions(QFile::ReadOwner|QFile::WriteOwner);
    if(file.write(bytes)!=bytes.size() || !file.commit()){if(error)*error="Could not save local draft.";return false;}return true;
}
}
