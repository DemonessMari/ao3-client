#pragma once
#include <QIconEngine>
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
        else if(kind=="refresh"){p->drawArc(QRectF(4,4,16,16),40*16,285*16);p->drawLine(19,3,19,9);p->drawLine(19,9,13,9);}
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
