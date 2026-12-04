#pragma once
#include <QDialog>
#include <QDialogButtonBox>
#include <QVBoxLayout>
#include <QFormLayout>
#include <QSlider>
#include <QPainter>
#include <QMouseEvent>
#include <QWheelEvent>
#include <functional>
class PictureCropView:public QWidget {
public:
 QImage image;double zoom=1,x=.5,y=.5;QPoint previous;std::function<void()> changed;
 explicit PictureCropView(QImage value,QWidget *parent=nullptr):QWidget(parent),image(std::move(value)){setMinimumSize(220,220);setAccessibleName("Profile picture crop preview");}
 QRect source()const{const int edge=qMax(1,int(qMin(image.width(),image.height())/zoom));return QRect(int((image.width()-edge)*x),int((image.height()-edge)*y),edge,edge);}
 QImage cropped()const{return image.copy(source()).scaled(256,256,Qt::IgnoreAspectRatio,Qt::SmoothTransformation);}
protected:
 void paintEvent(QPaintEvent *)override{QPainter p(this);p.fillRect(rect(),palette().window());p.setRenderHint(QPainter::SmoothPixmapTransform);const int side=qMin(width(),height())-8;QRect target((width()-side)/2,(height()-side)/2,side,side);p.drawImage(target,image,source());p.setRenderHint(QPainter::Antialiasing);p.setPen(QPen(Qt::white,2));p.drawEllipse(target);}
 void mousePressEvent(QMouseEvent *e)override{previous=e->position().toPoint();}
 void mouseMoveEvent(QMouseEvent *e)override{if(!(e->buttons()&Qt::LeftButton))return;const auto delta=e->position().toPoint()-previous;previous=e->position().toPoint();const auto crop=source();const double scale=double(crop.width())/qMax(1,qMin(width(),height())-8);x=qBound(0.,x-delta.x()*scale/qMax(1,image.width()-crop.width()),1.);y=qBound(0.,y-delta.y()*scale/qMax(1,image.height()-crop.height()),1.);update();if(changed)changed();}
 void wheelEvent(QWheelEvent *e)override{zoom=qBound(1.,zoom*(e->angleDelta().y()>0?1.1:1/1.1),5.);update();if(changed)changed();e->accept();}
};
inline QImage cropProfilePicture(QWidget *parent,const QImage &image){
 QDialog dialog(parent);dialog.setWindowTitle("Crop picture");dialog.resize(420,570);QVBoxLayout layout(&dialog);PictureCropView preview(image,&dialog);layout.addWidget(&preview,1);QFormLayout form;layout.addLayout(&form);
 QSlider zoom(Qt::Horizontal),x(Qt::Horizontal),y(Qt::Horizontal);zoom.setRange(100,500);zoom.setValue(100);for(auto *s:{&x,&y}){s->setRange(0,100);s->setValue(50);}zoom.setAccessibleName("Crop zoom");x.setAccessibleName("Crop horizontal position");y.setAccessibleName("Crop vertical position");form.addRow("Zoom",&zoom);form.addRow("Horizontal position",&x);form.addRow("Vertical position",&y);
 auto update=[&]{preview.zoom=zoom.value()/100.;preview.x=x.value()/100.;preview.y=y.value()/100.;preview.update();};for(auto *s:{&zoom,&x,&y})QObject::connect(s,&QSlider::valueChanged,&dialog,update);
 preview.changed=[&]{for(auto *s:{&zoom,&x,&y})s->blockSignals(true);zoom.setValue(qRound(preview.zoom*100));x.setValue(qRound(preview.x*100));y.setValue(qRound(preview.y*100));for(auto *s:{&zoom,&x,&y})s->blockSignals(false);};
 QDialogButtonBox buttons(QDialogButtonBox::Save|QDialogButtonBox::Cancel,&dialog);layout.addWidget(&buttons);QObject::connect(&buttons,&QDialogButtonBox::accepted,&dialog,&QDialog::accept);QObject::connect(&buttons,&QDialogButtonBox::rejected,&dialog,&QDialog::reject);return dialog.exec()==QDialog::Accepted?preview.cropped():QImage();
}
