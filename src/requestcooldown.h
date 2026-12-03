#pragma once
#include <QNetworkAccessManager>
#include <QNetworkReply>
#include <QDateTime>
#include <QLocale>
#include <QTimeZone>
#include <QTimer>
#include <memory>
#include <limits>

struct RequestCooldown {
    qint64 until=0;
    qint64 remaining(qint64 now=QDateTime::currentMSecsSinceEpoch())const{return qMax<qint64>(0,until-now);}
    void observe(int status,const QByteArray &retry,qint64 now=QDateTime::currentMSecsSinceEpoch()){
        if(status!=429)return;
        bool ok=false;const auto seconds=retry.trimmed().toLongLong(&ok);
        auto date=QDateTime::fromString(QString::fromLatin1(retry),Qt::RFC2822Date);
        if(!date.isValid() && retry.trimmed().endsWith(" GMT")){date=QLocale::c().toDateTime(QString::fromLatin1(retry).trimmed(),"ddd, dd MMM yyyy HH:mm:ss 'GMT'");date.setTimeZone(QTimeZone(0));}
        const auto next=ok && seconds>=0?now+qMin(seconds,(std::numeric_limits<qint64>::max()-now)/1000)*1000:date.isValid()?date.toMSecsSinceEpoch():now+60000;
        until=qMax(until,qMax(now+1000,next));
    }
};
class CooldownReply final:public QNetworkReply {
public:
    CooldownReply(const QNetworkRequest &request,qint64 remaining,QObject *parent):QNetworkReply(parent){
        setRequest(request);setUrl(request.url());setAttribute(QNetworkRequest::HttpStatusCodeAttribute,429);
        setRawHeader("Retry-After",QByteArray::number((remaining+999)/1000));
        setError(QNetworkReply::ContentAccessDenied,QString("AO3 rate limit: try again in %1 seconds.").arg((remaining+999)/1000));open(QIODevice::ReadOnly);
        QTimer::singleShot(0,this,[this]{setFinished(true);emit errorOccurred(error());emit finished();});
    }
    void abort()override{}
protected:qint64 readData(char *,qint64)override{return -1;}
};
class RateLimitedNetworkManager:public QNetworkAccessManager {
    std::shared_ptr<RequestCooldown> cooldown;
public:RateLimitedNetworkManager(std::shared_ptr<RequestCooldown> state,QObject *parent):QNetworkAccessManager(parent),cooldown(std::move(state)){}
protected:
    QNetworkReply *createRequest(Operation operation,const QNetworkRequest &request,QIODevice *data=nullptr)override{
        const bool ao3=request.url().host()=="archiveofourown.org";
        if(ao3 && cooldown->remaining()>0)return new CooldownReply(request,cooldown->remaining(),this);
        auto *reply=QNetworkAccessManager::createRequest(operation,request,data);
        if(ao3){auto record=[state=cooldown,reply]{state->observe(reply->attribute(QNetworkRequest::HttpStatusCodeAttribute).toInt(),reply->rawHeader("Retry-After"));};connect(reply,&QNetworkReply::metaDataChanged,reply,record);connect(reply,&QNetworkReply::finished,reply,record);}
        return reply;
    }
};
