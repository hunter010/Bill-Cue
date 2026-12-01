package com.delivery.bill.cue.data
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream

object Images {
    fun decode(data:String?):Bitmap? = data?.let { runCatching{val bytes=Base64.decode(it,Base64.NO_WRAP);BitmapFactory.decodeByteArray(bytes,0,bytes.size)}.getOrNull() }
    fun read(context:Context,uri:Uri):Bitmap {
        val bytes=context.contentResolver.openInputStream(uri)?.use{readLimited(it,5*1024*1024)}?:error("image")
        val options=BitmapFactory.Options().apply{inJustDecodeBounds=true};BitmapFactory.decodeByteArray(bytes,0,bytes.size,options)
        require(options.outWidth in 1..12000&&options.outHeight in 1..12000&&options.outMimeType in listOf("image/png","image/jpeg","image/webp"))
        var sample=1;while(options.outWidth/sample>1400||options.outHeight/sample>1400)sample*=2
        if(android.os.Build.VERSION.SDK_INT>=28) {
            return android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(java.nio.ByteBuffer.wrap(bytes))) { decoder,_,_->
                decoder.allocator=android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.setTargetSampleSize(sample)
            }
        }
        val bitmap=BitmapFactory.decodeByteArray(bytes,0,bytes.size,BitmapFactory.Options().apply{inSampleSize=sample})?:error("image")
        val orientation=runCatching{android.media.ExifInterface(java.io.ByteArrayInputStream(bytes)).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION,1)}.getOrDefault(1)
        val matrix=android.graphics.Matrix().apply {
            when(orientation){2->setScale(-1f,1f);3->setRotate(180f);4->setScale(1f,-1f);5->{setRotate(90f);postScale(-1f,1f)};6->setRotate(90f);7->{setRotate(-90f);postScale(-1f,1f)};8->setRotate(-90f)}
        }
        return if(matrix.isIdentity)bitmap else Bitmap.createBitmap(bitmap,0,0,bitmap.width,bitmap.height,matrix,true)
    }
    fun crop(bitmap:Bitmap,zoom:Float,centerX:Float,centerY:Float):String {
        val side=(minOf(bitmap.width,bitmap.height)/zoom).toInt().coerceAtLeast(1)
        val left=(centerX-side/2).toInt().coerceIn(0,bitmap.width-side);val top=(centerY-side/2).toInt().coerceIn(0,bitmap.height-side)
        val crop=Bitmap.createBitmap(bitmap,left,top,side,side);val resized=Bitmap.createScaledBitmap(crop,256,256,true)
        val bytes=ByteArrayOutputStream().use{resized.compress(Bitmap.CompressFormat.WEBP,88,it);it.toByteArray()}
        require(bytes.size<=250000)
        return Base64.encodeToString(bytes,Base64.NO_WRAP)
    }
}
fun readLimited(input:java.io.InputStream,limit:Int):ByteArray {
    val out=ByteArrayOutputStream();val buffer=ByteArray(8192)
    while(true){val count=input.read(buffer);if(count<0)break;require(out.size()+count<=limit);out.write(buffer,0,count)}
    return out.toByteArray()
}
