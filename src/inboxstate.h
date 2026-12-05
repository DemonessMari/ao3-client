#pragma once
#include "archivepages.h"
#include <QCryptographicHash>
#include <optional>
namespace InboxState {
constexpr qint64 interval=30*60*1000;
inline QString key(const QString &user){return "inbox/"+QString::fromLatin1(QCryptographicHash::hash(user.toUtf8(),QCryptographicHash::Sha256).toHex());}
inline std::optional<int> count(const QString &title){const auto match=QRegularExpression("\\b([0-9][0-9,]*) unread\\b",QRegularExpression::CaseInsensitiveOption).match(title);bool ok=false;const auto value=match.captured(1).remove(',').toInt(&ok);return match.hasMatch() && ok?std::optional<int>(value):std::nullopt;}
inline QStringList ids(const ArchivePage &page){QStringList values;for(const auto &entry:page.entries)if(entry.unread)values.append(key(entry.id));return values;}
inline bool fresh(int old,int count,const QStringList &seen,const QStringList &current){if(old<0 || count==0)return false;if(count>old)return true;for(const auto &id:current)if(!seen.contains(id))return true;return false;}
}
