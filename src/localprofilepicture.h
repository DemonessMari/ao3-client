#pragma once
#include <QCryptographicHash>
#include <QDir>
#include <QFile>
#include <QFileInfo>
#include <QImageReader>
#include <QSaveFile>
#include <QStandardPaths>

namespace LocalProfilePicture {
inline QString path(const QString &user) {
    return QStandardPaths::writableLocation(QStandardPaths::AppDataLocation)+"/local-profile-pictures/"+QString::fromLatin1(QCryptographicHash::hash(user.toCaseFolded().toUtf8(),QCryptographicHash::Sha256).toHex())+".png";
}
inline QImage load(const QString &user) { return user.isEmpty()?QImage():QImage(path(user)); }
inline bool save(const QString &user,const QString &source) {
    if(user.isEmpty() || QFileInfo(source).size()>2*1024*1024)return false;
    QImageReader reader(source);const auto size=reader.size();
    if(size.width()<=0 || size.height()<=0 || size.width()>4096 || size.height()>4096 || qint64(size.width())*size.height()>4*1024*1024)return false;
    const auto format=reader.format();if(format!="png" && format!="jpeg" && format!="gif")return false;
    reader.setAutoTransform(true);QImage image=reader.read();if(image.isNull())return false;
    image=image.scaled(256,256,Qt::KeepAspectRatio,Qt::SmoothTransformation);
    const auto target=path(user);if(!QDir().mkpath(QFileInfo(target).absolutePath()))return false;
    QSaveFile file(target);return file.open(QIODevice::WriteOnly) && image.save(&file,"PNG") && file.commit();
}
inline bool remove(const QString &user) { return QFile::remove(path(user)); }
}
