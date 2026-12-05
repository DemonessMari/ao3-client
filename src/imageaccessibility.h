#pragma once
#include <QSettings>
#include <QString>
#include "imagecolormodes.h"
inline QString imageAccessibilityCss(){
 QSettings s;if(s.value("accessibility/contrast",100).toInt()==100 && s.value("accessibility/brightness",100).toInt()==100 && s.value("accessibility/colors","original").toString()=="original")return {};const auto mode=s.value("accessibility/colors","original").toString();const auto filter=imageColorFilter(mode);
 return QString("img{filter:%1 contrast(%2) brightness(%3)!important}").arg(filter).arg(qBound(50,s.value("accessibility/contrast",100).toInt(),250)/100.).arg(qBound(50,s.value("accessibility/brightness",100).toInt(),150)/100.);
}
inline QString imageAccessibilityDefinitions(){return imageColorDefinitions();}

#include <QImage>
#include <QRegularExpression>
#include <cmath>
inline QImage adjustedContentImage(const QImage &source){
 QSettings settings;const auto mode=imageColorKey(settings.value("accessibility/colors","original").toString());const int contrast=settings.value("accessibility/contrast",100).toInt(),brightness=settings.value("accessibility/brightness",100).toInt();if(source.isNull() || (mode=="original" && contrast==100 && brightness==100))return source;
 QList<double> matrix;const auto match=QRegularExpression("id=\"ao3-"+QRegularExpression::escape(mode)+"\"[^>]*><feColorMatrix[^>]*values=\"([^\"]+)\"").match(imageColorDefinitions());if(match.hasMatch())for(const auto &value:match.captured(1).split(QRegularExpression("\\s+"),Qt::SkipEmptyParts))matrix.append(value.toDouble());
 double linear[256];for(int i=0;i<256;++i){const double c=i/255.;linear[i]=c<=.04045?c/12.92:std::pow((c+.055)/1.055,2.4);}auto gamma=[](double c){return c<=.0031308?c*12.92:1.055*std::pow(c,1./2.4)-.055;};const bool gray=mode=="gray" || mode=="achromatopsia";
 auto image=source.convertToFormat(QImage::Format_ARGB32);const double c=qBound(50,contrast,250)/100.,b=qBound(50,brightness,150)/100.;auto channel=[&](double value){if(mode=="achromatopsia")value=qBound(0.,(value-.5)*1.25+.5,1.)*.85;if(mode=="photophobia")value*=.65;return qRound(qBound(0.,qBound(0.,(value-.5)*c+.5,1.)*b,1.)*255);};
 for(int y=0;y<image.height();++y){auto *row=reinterpret_cast<QRgb*>(image.scanLine(y));for(int x=0;x<image.width();++x){const auto pixel=row[x];double r=qRed(pixel)/255.,g=qGreen(pixel)/255.,blue=qBlue(pixel)/255.;if(matrix.size()==20){const double a=linear[qRed(pixel)],d=linear[qGreen(pixel)],e=linear[qBlue(pixel)],alpha=qAlpha(pixel)/255.;r=gamma(qBound(0.,matrix[0]*a+matrix[1]*d+matrix[2]*e+matrix[3]*alpha+matrix[4],1.));g=gamma(qBound(0.,matrix[5]*a+matrix[6]*d+matrix[7]*e+matrix[8]*alpha+matrix[9],1.));blue=gamma(qBound(0.,matrix[10]*a+matrix[11]*d+matrix[12]*e+matrix[13]*alpha+matrix[14],1.));}if(gray)r=g=blue=.2126*r+.7152*g+.0722*blue;if(mode=="invert"){r=1-r;g=1-g;blue=1-blue;}row[x]=qRgba(channel(r),channel(g),channel(blue),qAlpha(pixel));}}
 return image;
}
