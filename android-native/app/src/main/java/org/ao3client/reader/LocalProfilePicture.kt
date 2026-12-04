package org.ao3client.reader

import android.graphics.Bitmap
import android.util.AtomicFile
import java.io.File
import java.security.MessageDigest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

internal class LocalProfilePictures(private val root:File) {
    private val cache=mutableMapOf<String,Bitmap?>()
    private fun file(user:String)=File(root,MessageDigest.getInstance("SHA-256").digest(user.lowercase(java.util.Locale.ROOT).toByteArray()).joinToString(""){"%02x".format(it)}+".png")
    @Synchronized fun load(user:String):Bitmap?=cache.getOrPut(user.lowercase(java.util.Locale.ROOT)){runCatching{file(user).takeIf{it.length() in 1..2097152}?.readBytes()?.let(::decodeAvatarBitmap)}.getOrNull()}
    @Synchronized fun save(user:String,bytes:ByteArray) = save(user,prepareLocalPicture(bytes))
    @Synchronized fun save(user:String,image:Bitmap) {
        require(user.isNotBlank())
        val scaled=Bitmap.createScaledBitmap(image,(image.width*minOf(1f,256f/maxOf(image.width,image.height))).toInt().coerceAtLeast(1),(image.height*minOf(1f,256f/maxOf(image.width,image.height))).toInt().coerceAtLeast(1),true)
        root.mkdirs();val target=AtomicFile(file(user));val output=target.startWrite()
        try{check(scaled.compress(Bitmap.CompressFormat.PNG,100,output));target.finishWrite(output)}catch(e:Exception){target.failWrite(output);throw e}
        cache[user.lowercase(java.util.Locale.ROOT)]=scaled
    }
    @Synchronized fun remove(user:String){AtomicFile(file(user)).delete();cache.remove(user.lowercase(java.util.Locale.ROOT))}
}

@Composable internal fun LocalProfilePictureControls(vm:ClientState) {
    val user=vm.username ?: return
    val context=LocalContext.current
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null)vm.importLocalProfilePicture(context.contentResolver,uri)}
    LocalPictureCrop(vm)
    val image=remember(user,vm.localPictureRevision){vm.localProfilePictures.load(user)}
    Text("Local profile picture",style=MaterialTheme.typography.titleLarge)
    SkinOutlinedButton(onClick={picker.launch(arrayOf("image/*"))},enabled=!vm.localPictureImporting,modifier=Modifier.fillMaxWidth()){ActionLabel(if(vm.localPictureImporting)"Importing…" else "Choose local picture")}
    if(image!=null)SkinOutlinedButton(onClick=vm::removeLocalProfilePicture,enabled=!vm.localPictureImporting,modifier=Modifier.fillMaxWidth()){ActionLabel("Use AO3 picture")}
}

internal fun prepareLocalPicture(bytes:ByteArray):Bitmap {
    require(bytes.size<=8*1024*1024){"Choose an image up to 8 MB."}
    val bounds=android.graphics.BitmapFactory.Options().apply{inJustDecodeBounds=true};android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
    require(bounds.outWidth in 1..16384 && bounds.outHeight in 1..16384 && bounds.outWidth.toLong()*bounds.outHeight<=64000000){"Unsupported image or image exceeds 64 megapixels."}
    val options=android.graphics.BitmapFactory.Options().apply{inSampleSize=1};while(maxOf(bounds.outWidth,bounds.outHeight)/options.inSampleSize>2048)options.inSampleSize*=2
    var image=android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size,options) ?: error("This image format is not supported on this device.")
    val orientation=runCatching{android.media.ExifInterface(bytes.inputStream()).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION,1)}.getOrDefault(1)
    val matrix=android.graphics.Matrix();when(orientation){2->matrix.setScale(-1f,1f);3->matrix.setRotate(180f);4->matrix.setScale(1f,-1f);5->{matrix.setRotate(90f);matrix.postScale(-1f,1f)};6->matrix.setRotate(90f);7->{matrix.setRotate(-90f);matrix.postScale(-1f,1f)};8->matrix.setRotate(270f)}
    if(!matrix.isIdentity)image=Bitmap.createBitmap(image,0,0,image.width,image.height,matrix,true)
    return image
}
internal fun pictureCrop(image:Bitmap,zoom:Float,x:Float,y:Float):android.graphics.Rect {
    val edge=(minOf(image.width,image.height)/zoom.coerceIn(1f,5f)).toInt().coerceAtLeast(1)
    val left=((image.width-edge)*x.coerceIn(0f,1f)).toInt();val top=((image.height-edge)*y.coerceIn(0f,1f)).toInt()
    return android.graphics.Rect(left,top,left+edge,top+edge)
}
