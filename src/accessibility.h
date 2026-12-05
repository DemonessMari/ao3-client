#pragma once
#include <QSettings>
#include "actionicon.h"
#include "imageaccessibility.h"
#include <QGroupBox>
#include <QFormLayout>
#include <QCheckBox>
#include <QSpinBox>
#include <QComboBox>
#include <functional>
inline QWidget *accessibilityControls(QWidget *parent,const std::function<void()> &changed,bool imageOnly=false){
 auto *box=new QGroupBox("Accessibility",parent);auto *form=new QFormLayout(box);QSettings s;
 auto *webImages=new QCheckBox("Load web images",box);webImages->setChecked(s.value("reader/loadContentImages",true).toBool());form->addRow(webImages);QObject::connect(webImages,&QCheckBox::toggled,box,[=](bool enabled){QSettings().setValue("reader/loadContentImages",enabled);changed();});
 if(!imageOnly)for(const auto &item:QList<QPair<QString,QString>>{{"High contrast","highContrast"},{"Reduce motion","reduceMotion"}}){auto *check=new QCheckBox(item.first,box);check->setChecked(s.value("accessibility/"+item.second,false).toBool());form->addRow(check);QObject::connect(check,&QCheckBox::toggled,box,[=](bool v){QSettings().setValue("accessibility/"+item.second,v);changed();});}
 for(const auto &item:QList<QPair<QString,QString>>{{"Image contrast","contrast"},{"Image brightness","brightness"}}){auto *value=new QSpinBox(box);value->setRange(50,item.second=="contrast"?250:150);value->setSuffix("%");value->setValue(s.value("accessibility/"+item.second,100).toInt());value->setAccessibleName(item.first);form->addRow(item.first,value);QObject::connect(value,&QSpinBox::valueChanged,box,[=](int v){QSettings().setValue("accessibility/"+item.second,v);changed();});}
 auto *colors=new QComboBox(box);for(const auto &item:imageColorOptions())colors->addItem(item.first,item.second);colors->setCurrentIndex(qMax(0,colors->findData(imageColorKey(s.value("accessibility/colors","original").toString()))));colors->setAccessibleName("Image vision mode");for(int i=0;i<colors->count();++i)setActionIcon(colors,i,"eye");form->addRow("Image vision mode",colors);QObject::connect(colors,&QComboBox::currentIndexChanged,box,[=]{QSettings().setValue("accessibility/colors",colors->currentData());changed();});return box;
}
