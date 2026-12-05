package org.ao3client.reader

import android.graphics.Bitmap
import kotlin.math.pow
import kotlin.math.roundToInt

internal fun adjustedContentImage(source:Bitmap,a:ReaderAccessibility):Bitmap{
 val mode=imageColorKey(a.colors);if(mode=="original" && a.contrast==100 && a.brightness==100)return source
 val matrix=Regex("id=\"ao3-${Regex.escape(mode)}\"[^>]*><feColorMatrix[^>]*values=\"([^\"]+)\"").find(IMAGE_FILTER_DEFS)?.groupValues?.get(1)?.trim()?.split(Regex("\\s+"))?.map{it.toDouble()}
 val linear=DoubleArray(256){val c=it/255.0;if(c<=.04045)c/12.92 else ((c+.055)/1.055).pow(2.4)}
 fun gamma(c:Double)=if(c<=.0031308)c*12.92 else 1.055*c.pow(1.0/2.4)-.055
 val pixels=IntArray(source.width*source.height);source.getPixels(pixels,0,source.width,0,0,source.width,source.height)
 val grayMode=mode=="gray" || mode=="achromatopsia"
 val contrast=a.contrast.coerceIn(50,250)/100.0;val brightness=a.brightness.coerceIn(50,150)/100.0
 for(i in pixels.indices){val pixel=pixels[i];var r=(pixel ushr 16 and 255)/255.0;var g=(pixel ushr 8 and 255)/255.0;var b=(pixel and 255)/255.0
  if(matrix!=null && matrix.size==20){val x=linear[pixel ushr 16 and 255];val y=linear[pixel ushr 8 and 255];val z=linear[pixel and 255];val alpha=(pixel ushr 24)/255.0;r=gamma((matrix[0]*x+matrix[1]*y+matrix[2]*z+matrix[3]*alpha+matrix[4]).coerceIn(0.0,1.0));g=gamma((matrix[5]*x+matrix[6]*y+matrix[7]*z+matrix[8]*alpha+matrix[9]).coerceIn(0.0,1.0));b=gamma((matrix[10]*x+matrix[11]*y+matrix[12]*z+matrix[13]*alpha+matrix[14]).coerceIn(0.0,1.0))}
  if(grayMode){val gray=.2126*r+.7152*g+.0722*b;r=gray;g=gray;b=gray}
  if(mode=="invert"){r=1-r;g=1-g;b=1-b}
  fun channel(value:Double):Int{var c=value;if(mode=="achromatopsia")c=((c-.5)*1.25+.5).coerceIn(0.0,1.0)*.85;if(mode=="photophobia")c*=.65;return (((c-.5)*contrast+.5).coerceIn(0.0,1.0)*brightness).coerceIn(0.0,1.0).times(255).roundToInt()}
  pixels[i]=(pixel and -0x1000000) or (channel(r) shl 16) or (channel(g) shl 8) or channel(b)
 }
 return Bitmap.createBitmap(pixels,source.width,source.height,Bitmap.Config.ARGB_8888)
}
