#pragma once
#include <QCryptographicHash>
#include <QDir>
#include <QFile>
#include <QFileInfo>
#include <QImageReader>
#include <QSaveFile>
#include <QStandardPaths>
#include "picturecrop.h"

namespace LocalProfilePicture {
inline QString path(const QString &user) {
    return QStandardPaths::writableLocation(QStandardPaths::AppDataLocation)+"/local-profile-pictures/"+QString::fromLatin1(QCryptographicHash::hash(user.toCaseFolded().toUtf8(),QCryptographicHash::Sha256).toHex())+".png";
}
inline QImage load(const QString &user) { return user.isEmpty()?QImage():QImage(path(user)); }
inline bool save(const QString &user,const QString &source,QWidget *cropParent=nullptr,bool *cancelled=nullptr) {
    if(user.isEmpty() || QFileInfo(source).size()>8*1024*1024)return false;
    QImageReader reader(source);const auto size=reader.size();
    if(size.width()<=0 || size.height()<=0 || size.width()>16384 || size.height()>16384 || qint64(size.width())*size.height()>64000000)return false;
    if(!reader.canRead())return false;reader.setScaledSize(size.scaled(2048,2048,Qt::KeepAspectRatio));
    reader.setAutoTransform(true);QImage image=reader.read();if(image.isNull())return false;
    if(cropParent){image=cropProfilePicture(cropParent,image);if(image.isNull()){if(cancelled)*cancelled=true;return false;}}
    image=image.scaled(256,256,Qt::KeepAspectRatio,Qt::SmoothTransformation);
    const auto target=path(user);if(!QDir().mkpath(QFileInfo(target).absolutePath()))return false;
    QSaveFile file(target);return file.open(QIODevice::WriteOnly) && image.save(&file,"PNG") && file.commit();
}
inline bool remove(const QString &user) { return QFile::remove(path(user)); }
}
