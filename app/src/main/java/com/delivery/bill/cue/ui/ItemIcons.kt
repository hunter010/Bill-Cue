@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.delivery.bill.cue.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.*
import com.delivery.bill.cue.R
import com.delivery.bill.cue.t
import com.delivery.bill.cue.data.*
import com.delivery.bill.cue.domain.BillKind
import kotlinx.coroutines.*

private val iconChoices=listOf("home","all","music","wifi","bolt","drop","cloud","shield","phone","fitness","card","gift")
@Composable internal fun ItemIcon(name:String,kind:BillKind,key:String?,data:String?,size:Int=46) {
    val bitmap by produceState<android.graphics.Bitmap?>(null,data) { value=withContext(Dispatchers.Default){Images.decode(data)} }
    val brand=mapOf("netflix" to ("N" to 0xFFE50914),"spotify" to ("≋" to 0xFF1DB954),"youtube" to ("▶" to 0xFFFF0000),"disney" to ("D+" to 0xFF153B85),"prime" to ("▶" to 0xFF0879BD),"adobe" to ("A" to 0xFFFA2525),"google" to ("G" to 0xFF4285F4))
    Surface(Modifier.size(size.dp),shape=RoundedCornerShape(if(size>50)20.dp else 14.dp),color=if(kind==BillKind.BILL)MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer) {
        Box(contentAlignment=Alignment.Center) {
            if(bitmap!=null)Image(bitmap!!.asImageBitmap(),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
            else if(key in brand)Text(brand.getValue(key!!).first,color=Color(brand.getValue(key).second),fontSize=(size*.47f).sp,fontWeight=androidx.compose.ui.text.font.FontWeight.Bold)
            else {
                val image=when(key){"home"->Icons.Outlined.Home;"music"->Icons.Outlined.MusicNote;"wifi"->Icons.Outlined.Wifi;"bolt"->Icons.Outlined.Bolt;"drop"->Icons.Outlined.WaterDrop;"cloud"->Icons.Outlined.Cloud;"shield"->Icons.Outlined.Shield;"phone"->Icons.Outlined.PhoneAndroid;"fitness"->Icons.Outlined.FitnessCenter;"card"->Icons.Outlined.CreditCard;"gift"->Icons.Outlined.CardGiftcard;"chat"->Icons.Outlined.ChatBubbleOutline;else->if(kind==BillKind.BILL)Icons.Outlined.ReceiptLong else Icons.Outlined.Subscriptions}
                Icon(image,null,Modifier.size((size*.55f).dp),tint=MaterialTheme.colorScheme.primary)
            }
        }
    }
}
@Composable internal fun IconEditor(name:String,kind:BillKind,key:String?,data:String?,onChange:(String?,String?)->Unit) {
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    var choices by remember{mutableStateOf(false)};var crop by remember{mutableStateOf<android.graphics.Bitmap?>(null)}
    var error by remember{mutableStateOf<String?>(null)};var loading by remember{mutableStateOf(false)}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()){uri->if(uri!=null)scope.launch{
        loading=true;try{crop=withContext(Dispatchers.IO){Images.read(context,uri)}}catch(_:Exception){error=t(R.string.icon_image_invalid)}finally{loading=false}
    }}
    Column {
        Box(Modifier.testTag("item_icon_editor").clickable{choices=true}){ItemIcon(name,kind,key,data,68);Icon(Icons.Outlined.Edit,t(R.string.icon_change),Modifier.align(Alignment.BottomEnd).size(20.dp),tint=MaterialTheme.colorScheme.primary)}
        if(loading)CircularProgressIndicator(Modifier.size(22.dp))
        error?.let{Text(it,color=MaterialTheme.colorScheme.error,fontSize=11.sp)}
    }
    if(choices)ModalBottomSheet(onDismissRequest={choices=false}){
        Column(Modifier.fillMaxWidth().padding(horizontal=22.dp).padding(bottom=28.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text(t(R.string.icon_choose),style=MaterialTheme.typography.headlineSmall)
            OutlinedButton(onClick={choices=false;picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))},modifier=Modifier.fillMaxWidth().testTag("choose_icon_image")){Text(t(R.string.icon_choose_image))}
            Text(t(R.string.icon_image_hint),style=MaterialTheme.typography.bodySmall)
            iconChoices.chunked(4).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                row.forEach{choice->Surface(onClick={onChange(choice,null);choices=false},modifier=Modifier.weight(1f).testTag("icon_$choice"),shape=RoundedCornerShape(14.dp),color=if(key==choice)MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface){Box(Modifier.padding(8.dp),contentAlignment=Alignment.Center){ItemIcon(name,kind,choice,null)}}}
            }}
            TextButton(onClick={onChange(null,null);choices=false}){Text(t(R.string.icon_reset))}
        }
    }
    crop?.let{image->ImageCropDialog(image,{crop=null}){encoded->onChange(null,encoded);crop=null}}
}
@Composable private fun ImageCropDialog(bitmap:android.graphics.Bitmap,dismiss:()->Unit,done:(String)->Unit){
    var zoom by remember{mutableFloatStateOf(1f)};var cx by remember{mutableFloatStateOf(bitmap.width/2f)};var cy by remember{mutableFloatStateOf(bitmap.height/2f)}
    var error by remember{mutableStateOf(false)}
    AlertDialog(onDismissRequest=dismiss,title={Text(t(R.string.icon_crop))},text={Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
        Text(t(R.string.icon_crop_hint),style=MaterialTheme.typography.bodySmall)
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(20.dp)).pointerInput(zoom){detectDragGestures{change,drag->change.consume();val side=minOf(bitmap.width,bitmap.height)/zoom;cx=(cx-drag.x*side/size.width).coerceIn(side/2,bitmap.width-side/2);cy=(cy-drag.y*side/size.height).coerceIn(side/2,bitmap.height-side/2)}}){
            val side=(minOf(bitmap.width,bitmap.height)/zoom).toInt().coerceAtLeast(1)
            val x=(cx-side/2).toInt().coerceIn(0,bitmap.width-side);val y=(cy-side/2).toInt().coerceIn(0,bitmap.height-side)
            drawImage(bitmap.asImageBitmap(),srcOffset=IntOffset(x,y),srcSize=IntSize(side,side),dstSize=IntSize(size.width.toInt(),size.height.toInt()))
        }
        Slider(value=zoom,onValueChange={zoom=it},valueRange=1f..3f)
        if(error)Text(t(R.string.icon_image_invalid),color=MaterialTheme.colorScheme.error)
    }},confirmButton={TextButton(onClick={runCatching{Images.crop(bitmap,zoom,cx,cy)}.onSuccess(done).onFailure{error=true}}){Text(t(R.string.icon_use_image))}},dismissButton={TextButton(onClick=dismiss){Text(t(R.string.cancel))}})
}
