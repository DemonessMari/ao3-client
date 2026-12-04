#pragma once
#include <QSettings>
#include <QString>
#include "imagecolormodes.h"
inline QString imageAccessibilityCss(){
 QSettings s;if(s.value("accessibility/contrast",100).toInt()==100 && s.value("accessibility/brightness",100).toInt()==100 && s.value("accessibility/colors","original").toString()=="original")return {};const auto mode=s.value("accessibility/colors","original").toString();const auto filter=imageColorFilter(mode);
 return QString("img{filter:%1 contrast(%2) brightness(%3)!important}").arg(filter).arg(qBound(50,s.value("accessibility/contrast",100).toInt(),250)/100.).arg(qBound(50,s.value("accessibility/brightness",100).toInt(),150)/100.);
}
inline QString imageAccessibilityDefinitions(){return imageColorDefinitions();}
