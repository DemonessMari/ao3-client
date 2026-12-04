package org.ao3client.reader

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.*

@Composable internal fun LocalPictureCrop(vm:ClientState) {
 val image=vm.localPictureDraft ?: return
 var zoom by rememberSaveable(image){mutableFloatStateOf(1f)};var x by rememberSaveable(image){mutableFloatStateOf(.5f)};var y by rememberSaveable(image){mutableFloatStateOf(.5f)}
 AlertDialog(onDismissRequest=vm::cancelLocalPicture,title={Text("Crop picture")},text={Column(Modifier.fillMaxWidth().heightIn(max=(androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp*.6f).dp).verticalScroll(rememberScrollState())){
  Canvas(Modifier.fillMaxWidth().aspectRatio(1f).semantics{contentDescription="Profile picture crop preview"}.pointerInput(image){detectTransformGestures{_,pan,scale,_->zoom=(zoom*scale).coerceIn(1f,5f);val edge=minOf(image.width,image.height)/zoom;x=(x-pan.x/size.width*edge/(image.width-edge).coerceAtLeast(1f)).coerceIn(0f,1f);y=(y-pan.y/size.height*edge/(image.height-edge).coerceAtLeast(1f)).coerceIn(0f,1f)}}){val r=pictureCrop(image,zoom,x,y);drawImage(image.asImageBitmap(),srcOffset=IntOffset(r.left,r.top),srcSize=IntSize(r.width(),r.height()),dstSize=IntSize(size.width.toInt(),size.height.toInt()));drawCircle(Color.White,radius=size.minDimension/2-2,style=Stroke(2.dp.toPx()))}
  Text("Zoom");Slider(zoom,{zoom=it},valueRange=1f..5f,modifier=Modifier.semantics{contentDescription="Crop zoom"})
  Text("Horizontal position");Slider(x,{x=it},modifier=Modifier.semantics{contentDescription="Crop horizontal position"})
  Text("Vertical position");Slider(y,{y=it},modifier=Modifier.semantics{contentDescription="Crop vertical position"})
  SkinTextButton(onClick={zoom=1f;x=.5f;y=.5f}){ActionLabel("Reset")}
 }},confirmButton={SkinTextButton(onClick={vm.cropLocalPicture(zoom,x,y)}){ActionLabel("Save")}},dismissButton={SkinTextButton(onClick=vm::cancelLocalPicture){ActionLabel("Cancel")}})
}
