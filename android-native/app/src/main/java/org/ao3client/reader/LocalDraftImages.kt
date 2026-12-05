package org.ao3client.reader

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.InputStream

internal object LocalDraftImages {
    const val maxEncoded=1400000
    private val prefix=Regex("^data:image/(png|jpeg|webp);base64,[A-Za-z0-9+/]+={0,2}$")
    fun local(value:String)=value.length<=maxEncoded && prefix.matches(value)
    fun contains(html:String)=org.jsoup.Jsoup.parseBodyFragment(html).select("img[src]").any{it.attr("src").startsWith("data:",true) || it.attr("src").startsWith("file:",true) || it.attr("src").startsWith("content:",true)}
    fun decode(value:String):Bitmap? {
        if(!local(value))return null
        return runCatching {
            val bytes=Base64.decode(value.substringAfter(','),Base64.NO_WRAP)
            val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true};BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
            require(bounds.outWidth in 1..1600 && bounds.outHeight in 1..1600)
            BitmapFactory.decodeByteArray(bytes,0,bytes.size)
        }.getOrNull()
    }
    fun import(input:InputStream):String {
        val out=ByteArrayOutputStream();val buffer=ByteArray(8192)
        while(true){val n=input.read(buffer);if(n<0)break;require(out.size()+n<=16*1024*1024){"Choose an image smaller than 16 MB."};out.write(buffer,0,n)}
        val bytes=out.toByteArray();val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true};BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
        require(bounds.outWidth>0 && bounds.outHeight>0 && bounds.outWidth.toLong()*bounds.outHeight<=100000000){"Could not open this image."}
        var sample=1;while(maxOf(bounds.outWidth,bounds.outHeight)/sample>3200)sample*=2
        val decoded=BitmapFactory.decodeByteArray(bytes,0,bytes.size,BitmapFactory.Options().apply{inSampleSize=sample}) ?: error("Could not open this image.")
        val orientation=runCatching{android.media.ExifInterface(bytes.inputStream()).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION,1)}.getOrDefault(1)
        val matrix=android.graphics.Matrix().apply{when(orientation){2->setScale(-1f,1f);3->setRotate(180f);4->setScale(1f,-1f);5->{setRotate(90f);postScale(-1f,1f)};6->setRotate(90f);7->{setRotate(270f);postScale(-1f,1f)};8->setRotate(270f)}}
        val bitmap=if(orientation in 2..8)Bitmap.createBitmap(decoded,0,0,decoded.width,decoded.height,matrix,true).also{if(it!==decoded)decoded.recycle()} else decoded
        try {
            var edge=1600
            repeat(7){
                val scale=minOf(1f,edge.toFloat()/maxOf(bitmap.width,bitmap.height));val scaled=Bitmap.createScaledBitmap(bitmap,(bitmap.width*scale).toInt().coerceAtLeast(1),(bitmap.height*scale).toInt().coerceAtLeast(1),true)
                try {val encoded=ByteArrayOutputStream();val alpha=scaled.hasAlpha();check(scaled.compress(if(alpha)Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG,88,encoded)){"Could not copy this image."}
                    val value="data:image/${if(alpha)"png" else "jpeg"};base64,"+Base64.encodeToString(encoded.toByteArray(),Base64.NO_WRAP)
                    if(value.length<=maxEncoded)return value
                }finally{if(scaled!==bitmap)scaled.recycle()}
                edge=(edge*.75).toInt()
            }
            error("Image is too detailed. Choose a smaller image.")
        }finally{bitmap.recycle()}
    }
    const val postingMessage="Local images need hosted HTTPS URLs before posting to AO3. Your local draft is unchanged."
}
