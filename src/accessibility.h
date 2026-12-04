#pragma once
#include <QSettings>
#include "imageaccessibility.h"
#include <QGroupBox>
#include <QFormLayout>
#include <QCheckBox>
#include <QSpinBox>
#include <QComboBox>
#include <functional>
inline QWidget *accessibilityControls(QWidget *parent,const std::function<void()> &changed,bool imageOnly=false){
 auto *box=new QGroupBox("Accessibility",parent);auto *form=new QFormLayout(box);QSettings s;
 if(!imageOnly)for(const auto &item:QList<QPair<QString,QString>>{{"High contrast","highContrast"},{"Reduce motion","reduceMotion"}}){auto *check=new QCheckBox(item.first,box);check->setChecked(s.value("accessibility/"+item.second,false).toBool());form->addRow(check);QObject::connect(check,&QCheckBox::toggled,box,[=](bool v){QSettings().setValue("accessibility/"+item.second,v);changed();});}
 for(const auto &item:QList<QPair<QString,QString>>{{"Image contrast","contrast"},{"Image brightness","brightness"}}){auto *value=new QSpinBox(box);value->setRange(50,item.second=="contrast"?250:150);value->setSuffix("%");value->setValue(s.value("accessibility/"+item.second,100).toInt());value->setAccessibleName(item.first);form->addRow(item.first,value);QObject::connect(value,&QSpinBox::valueChanged,box,[=](int v){QSettings().setValue("accessibility/"+item.second,v);changed();});}
 auto *colors=new QComboBox(box);for(const auto &item:QList<QPair<QString,QString>>{{"Original","original"},{"Grayscale","gray"},{"Inverted","invert"},{"Red/green contrast","red-green"},{"Blue/yellow contrast","blue-yellow"}})colors->addItem(item.first,item.second);colors->setCurrentIndex(qMax(0,colors->findData(s.value("accessibility/colors","original"))));colors->setAccessibleName("Image colors");form->addRow("Image colors",colors);QObject::connect(colors,&QComboBox::currentIndexChanged,box,[=]{QSettings().setValue("accessibility/colors",colors->currentData());changed();});return box;
}
