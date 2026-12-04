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
    @Synchronized fun save(user:String,bytes:ByteArray) {
        require(user.isNotBlank())
        var image=decodeAvatarBitmap(bytes) ?: error("Choose a PNG, JPEG or GIF up to 2 MB and 4 megapixels.")
    val orientation=runCatching{android.media.ExifInterface(java.io.ByteArrayInputStream(bytes)).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION,1)}.getOrDefault(1)
    val matrix=android.graphics.Matrix()
    when(orientation){2->matrix.setScale(-1f,1f);3->matrix.setRotate(180f);4->matrix.setScale(1f,-1f);5->{matrix.setRotate(90f);matrix.postScale(-1f,1f)};6->matrix.setRotate(90f);7->{matrix.setRotate(-90f);matrix.postScale(-1f,1f)};8->matrix.setRotate(270f)}
    if(!matrix.isIdentity){val rotated=Bitmap.createBitmap(image,0,0,image.width,image.height,matrix,true);if(rotated!==image)image.recycle();image=rotated}
        root.mkdirs();val target=AtomicFile(file(user));val output=target.startWrite()
        try{check(image.compress(Bitmap.CompressFormat.PNG,100,output));target.finishWrite(output)}catch(e:Exception){target.failWrite(output);throw e}
        cache[user.lowercase(java.util.Locale.ROOT)]=image
    }
    @Synchronized fun remove(user:String){AtomicFile(file(user)).delete();cache.remove(user.lowercase(java.util.Locale.ROOT))}
}

@Composable internal fun LocalProfilePictureControls(vm:ClientState) {
    val user=vm.username ?: return
    val context=LocalContext.current
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null)vm.importLocalProfilePicture(context.contentResolver,uri)}
    val image=remember(user,vm.localPictureRevision){vm.localProfilePictures.load(user)}
    Text("Local profile picture",style=MaterialTheme.typography.titleLarge)
    Text("Only used in this app on this device. Your AO3 picture stays unchanged.",style=MaterialTheme.typography.bodySmall)
    SkinOutlinedButton(onClick={picker.launch(arrayOf("image/png","image/jpeg","image/gif"))},enabled=!vm.localPictureImporting,modifier=Modifier.fillMaxWidth()){Text(if(vm.localPictureImporting)"Importing…" else "Choose local picture")}
    if(image!=null)SkinOutlinedButton(onClick=vm::removeLocalProfilePicture,enabled=!vm.localPictureImporting,modifier=Modifier.fillMaxWidth()){Text("Use AO3 picture")}
}
