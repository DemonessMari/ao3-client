#pragma once
#include <QSettings>
#include <QString>
inline QString imageAccessibilityCss(){
 QSettings s;if(s.value("accessibility/contrast",100).toInt()==100 && s.value("accessibility/brightness",100).toInt()==100 && s.value("accessibility/colors","original").toString()=="original")return {};const auto mode=s.value("accessibility/colors","original").toString();QString filter;if(mode=="gray")filter="grayscale(1)";else if(mode=="invert")filter="invert(1)";else if(mode=="red-green")filter="url(#ao3-rg)";else if(mode=="blue-yellow")filter="url(#ao3-by)";
 return QString("img{filter:%1 contrast(%2) brightness(%3)!important}").arg(filter).arg(qBound(50,s.value("accessibility/contrast",100).toInt(),250)/100.).arg(qBound(50,s.value("accessibility/brightness",100).toInt(),150)/100.);
}
inline QString imageAccessibilityDefinitions(){return QString::fromUtf8(R"a(<svg xmlns="http://www.w3.org/2000/svg" width="0" height="0" style="position:absolute;overflow:hidden" aria-hidden="true"><defs><filter id="ao3-rg" color-interpolation-filters="sRGB"><feColorMatrix type="matrix" values="1 0 0 0 0 0 1 0 0 0 .7 -.7 1 0 0 0 0 0 1 0"/></filter><filter id="ao3-by" color-interpolation-filters="sRGB"><feColorMatrix type="matrix" values=".65 -.35 .7 0 0 0 1 0 0 0 0 0 1 0 0 0 0 0 1 0"/></filter></defs></svg>)a");}
