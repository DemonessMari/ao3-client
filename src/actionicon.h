#pragma once
#include <QIconEngine>
#include <QAction>
#include <QAbstractButton>
#include <QEvent>
#include <QApplication>
#include <QPainter>
#include <QPainterPath>
class ActionIconEngine:public QIconEngine {
    QString kind;
    QPalette palette;
public:explicit ActionIconEngine(QString name,QPalette colors=QApplication::palette()):kind(std::move(name)),palette(std::move(colors)){}
    QIconEngine *clone()const override{return new ActionIconEngine(kind,palette);}
    QPixmap pixmap(const QSize &size,QIcon::Mode mode,QIcon::State state)override{QPixmap image(size);image.fill(Qt::transparent);QPainter painter(&image);paint(&painter,QRect(QPoint(),size),mode,state);return image;}
    void paint(QPainter *p,const QRect &rect,QIcon::Mode mode,QIcon::State state)override{
        p->save();p->setRenderHint(QPainter::Antialiasing);p->translate(rect.center());const auto scale=qMin(rect.width(),rect.height())/24.;p->scale(scale,scale);p->translate(-12,-12);
        const auto color=palette.color(mode==QIcon::Disabled?QPalette::Disabled:QPalette::Active,QPalette::ButtonText);p->setPen(QPen(color,2,Qt::SolidLine,Qt::RoundCap,Qt::RoundJoin));p->setBrush(Qt::NoBrush);
        if(kind=="favorite"){QPainterPath h;h.moveTo(12,21);h.cubicTo(8,17,2,13,2,7);h.cubicTo(2,1,10,1,12,6);h.cubicTo(14,1,22,1,22,7);h.cubicTo(22,13,16,17,12,21);if(state==QIcon::On)p->setBrush(color);p->drawPath(h);}
        else if(kind=="bookmark"){QPolygonF shape;shape<<QPointF(6,3)<<QPointF(18,3)<<QPointF(18,21)<<QPointF(12,17)<<QPointF(6,21);p->drawPolygon(shape);}
        else if(kind=="download"){p->drawLine(12,3,12,16);p->drawLine(7,11,12,16);p->drawLine(17,11,12,16);p->drawLine(4,17,4,21);p->drawLine(4,21,20,21);p->drawLine(20,21,20,17);}
        else if(kind=="subscribe" || kind=="unsubscribe"){QPainterPath bell;bell.moveTo(6,15);bell.lineTo(6,9);bell.cubicTo(6,5.7,8.7,3,12,3);bell.cubicTo(15.3,3,18,5.7,18,9);bell.lineTo(18,15);bell.lineTo(21,18);bell.lineTo(3,18);bell.closeSubpath();p->drawPath(bell);p->drawArc(QRectF(10,19,4,3),180*16,180*16);if(kind=="unsubscribe")p->drawLine(3,3,21,21);}
        else if(kind=="warning"){QPolygonF triangle;triangle<<QPointF(12,3)<<QPointF(22,21)<<QPointF(2,21);p->drawPolygon(triangle);p->drawLine(12,9,12,14);p->drawPoint(12,18);}
        else if(kind=="clock"){p->drawEllipse(QRectF(2,2,20,20));p->drawLine(12,6,12,12);p->drawLine(12,12,17,15);}
        else if(kind=="check"){p->drawLine(4,12,9,17);p->drawLine(9,17,21,5);}
        else if(kind=="bookmark-online"){p->drawRoundedRect(QRectF(3,3,17,18),2,2);p->drawLine(3,17,20,17);QPolygonF ribbon;ribbon<<QPointF(12,3)<<QPointF(12,12)<<QPointF(15,10)<<QPointF(18,12)<<QPointF(18,3);p->drawPolyline(ribbon);}
        else if(kind=="comments"){QPolygonF bubble;bubble<<QPointF(3,3)<<QPointF(21,3)<<QPointF(21,17)<<QPointF(8,17)<<QPointF(3,22);p->drawPolygon(bubble);}
        else if(kind=="fullscreen"){for(int x:{3,21})for(int y:{3,21}){p->drawLine(x,y,x+(x==3?6:-6),y);p->drawLine(x,y,x,y+(y==3?6:-6));}}
        else if(kind=="speech"){QPolygonF speaker;speaker<<QPointF(3,9)<<QPointF(7,9)<<QPointF(12,4)<<QPointF(12,20)<<QPointF(7,15)<<QPointF(3,15);p->drawPolygon(speaker);p->drawArc(QRectF(10,6,10,12),-60*16,120*16);}
        else if(kind=="refresh"){p->drawArc(QRectF(4,4,16,16),40*16,285*16);p->drawLine(19,3,19,9);p->drawLine(19,9,13,9);}
        else if(kind=="close"){p->drawLine(5,5,19,19);p->drawLine(19,5,5,19);}
        else if(kind=="delete"){p->drawLine(3,6,21,6);p->drawLine(8,3,16,3);p->drawRect(6,6,12,15);p->drawLine(10,10,10,18);p->drawLine(14,10,14,18);}
        else if(kind=="person"){p->drawEllipse(QRectF(8,2,8,8));p->drawArc(QRectF(3,12,18,18),0,180*16);}
        else if(kind=="picture"){p->drawRoundedRect(QRectF(2,3,20,18),2,2);p->drawEllipse(QPointF(16,8),2,2);QPolygonF path;path<<QPointF(3,19)<<QPointF(9,11)<<QPointF(14,17)<<QPointF(18,13)<<QPointF(21,19);p->drawPolyline(path);}
        else if(kind=="crop"){p->drawLine(6,2,6,18);p->drawLine(2,6,18,6);p->drawLine(6,18,22,18);p->drawLine(18,6,18,22);}
        else if(kind=="search"){p->drawEllipse(QRectF(3,3,13,13));p->drawLine(15,15,22,22);}
        else if(kind=="settings" || kind=="filter"){for(int y:{5,12,19}){p->drawLine(3,y,21,y);p->drawEllipse(QPointF(y==12?15:8,y),2,2);}}
        else if(kind=="folder"){QPolygonF f;f<<QPointF(2,5)<<QPointF(9,5)<<QPointF(12,8)<<QPointF(22,8)<<QPointF(22,21)<<QPointF(2,21);p->drawPolygon(f);}
        else if(kind=="document"){p->drawRect(5,2,14,20);p->drawLine(8,8,16,8);p->drawLine(8,12,16,12);p->drawLine(8,16,14,16);}
        else if(kind=="mail"){p->drawRect(2,4,20,16);p->drawLine(2,4,12,13);p->drawLine(12,13,22,4);}
        else if(kind=="previous" || kind=="next"){const int x=kind=="previous"?15:9;const int tip=24-x;p->drawLine(x,5,tip,12);p->drawLine(tip,12,x,19);}
        else if(kind=="clipboard"){p->drawRect(4,5,16,17);p->drawRect(8,3,8,4);}
        else if(kind=="language"){p->drawEllipse(QRectF(2,2,20,20));p->drawEllipse(QRectF(7,2,10,20));p->drawLine(3,8,21,8);p->drawLine(3,16,21,16);}
        else if(kind=="gift"){p->drawRect(3,8,18,4);p->drawRect(5,12,14,10);p->drawLine(12,8,12,22);p->drawEllipse(QRectF(5,2,7,6));p->drawEllipse(QRectF(12,2,7,6));}
        else if(kind=="chart"){p->drawLine(3,2,3,21);p->drawLine(3,21,22,21);p->drawLine(7,17,7,11);p->drawLine(12,17,12,6);p->drawLine(17,17,17,3);}
        else if(kind=="palette"){QPainterPath shape;shape.moveTo(21,12);shape.cubicTo(21,0,2,0,2,12);shape.cubicTo(2,24,16,24,13,17);shape.cubicTo(11,12,21,19,21,12);p->drawPath(shape);for(auto pt:{QPointF(7,8),QPointF(12,6),QPointF(17,9)})p->drawPoint(pt);}
        else if(kind=="link" || kind=="unlink"){p->drawArc(QRectF(11,2,11,11),-90*16,280*16);p->drawArc(QRectF(2,11,11,11),90*16,280*16);p->drawLine(8,16,16,8);if(kind=="unlink")p->drawLine(3,3,21,21);}
        else if(kind=="key"){p->drawEllipse(QRectF(2,3,10,10));p->drawLine(10,12,20,22);p->drawLine(20,22,23,19);p->drawLine(17,19,20,16);}
        else if(kind=="tag"){QPolygonF tag;tag<<QPointF(2,3)<<QPointF(11,3)<<QPointF(22,14)<<QPointF(13,23)<<QPointF(2,12);p->drawPolygon(tag);p->drawPoint(6,7);}
        else if(kind=="upload"){p->drawLine(12,17,12,3);p->drawLine(6,9,12,3);p->drawLine(12,3,18,9);p->drawLine(3,17,3,22);p->drawLine(3,22,21,22);p->drawLine(21,22,21,17);}
        else if(kind=="info"){p->drawEllipse(QRectF(2,2,20,20));p->drawPoint(12,7);p->drawLine(12,11,12,18);}
        p->restore();
    }
};
inline QIcon actionIcon(const QString &name,const QPalette &palette=QApplication::palette()){return QIcon(new ActionIconEngine(name,palette));}
class ActionIconPalette:public QObject {
    QAbstractButton *button;QString name;
public:ActionIconPalette(QAbstractButton *target,QString kind):QObject(target),button(target),name(std::move(kind)){button->setIcon(actionIcon(name,button->palette()));button->installEventFilter(this);}
protected:bool eventFilter(QObject *,QEvent *event)override{if(event->type()==QEvent::PaletteChange)button->setIcon(actionIcon(name,button->palette()));return false;}
};
inline void setActionIcon(QAbstractButton *button,const QString &name){new ActionIconPalette(button,name);}

class ActionMenuIconPalette:public QObject {
    QAction *action;QWidget *owner;QString name;
public:ActionMenuIconPalette(QAction *target,QWidget *widget,QString kind):QObject(target),action(target),owner(widget),name(std::move(kind)){action->setIcon(actionIcon(name,owner->palette()));owner->installEventFilter(this);}
protected:bool eventFilter(QObject *,QEvent *event)override{if(event->type()==QEvent::PaletteChange)action->setIcon(actionIcon(name,owner->palette()));return false;}
};
inline void setActionIcon(QAction *action,const QString &name,QWidget *owner){new ActionMenuIconPalette(action,owner,name);}
