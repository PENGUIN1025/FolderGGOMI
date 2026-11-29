package com.aggro1025.jeopda.ui.folder

import android.graphics.BitmapFactory
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import com.aggro1025.jeopda.ui.theme.FolderTheme
import kotlinx.coroutines.delay
import kotlin.math.*

private data class CatProp(val kind: String, val x: Float, val y: Float)
@Composable
internal fun KkomiRoom(theme: FolderTheme, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val artwork = remember(theme, context) {
        runCatching { context.assets.open(theme.id + ".webp").use { BitmapFactory.decodeStream(it)?.let { bitmap ->
            val left = (bitmap.width * 0.025f).toInt()
            val right = (bitmap.width * 0.015f).toInt()
            android.graphics.Bitmap.createBitmap(bitmap, left, 0, bitmap.width - left - right, bitmap.height).asImageBitmap()
        } } }.getOrNull()
    }
    if (artwork != null) {
        KkomiArtwork(artwork, theme, modifier)
        return
    }
    val dark = theme == FolderTheme.KKODOL
    val duo = theme == FolderTheme.KKOMI_DUO
    val cats = if (duo) listOf(CatProp("white",38f,61f), CatProp("black",65f,61f)) else listOf(CatProp(if(dark) "black" else "white",50f,58f))
    val props = remember(theme) { when {
        duo -> listOf(CatProp("window",16f,20f),CatProp("frame",70f,20f),CatProp("books",88f,34f),CatProp("box",12f,79f),CatProp("cushion",87f,65f),CatProp("cup",91f,87f),CatProp("food",52f,83f))
        dark -> listOf(CatProp("window",83f,18f),CatProp("frame",15f,30f),CatProp("books",17f,75f),CatProp("cup",17f,58f),CatProp("fish",25f,91f),CatProp("lamp",87f,61f))
        else -> listOf(CatProp("lamp",84f,20f),CatProp("yarn",17f,86f),CatProp("cup",85f,86f))
    } }
    val events = remember(theme) { mutableStateMapOf<String,Long>() }
    var lamp by remember(theme) { mutableStateOf(true) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(theme) { while(true) { now = System.currentTimeMillis(); delay(40) } }
    val ink = if(dark) Color(0xFFF5EEE3) else Color(0xFF242120)
    val paper = if(dark) Color(0xFF292929) else Color(0xFFFFFAF2)
    val gold = Color(0xFFE8C88F)
    Canvas(modifier.pointerInput(theme) {
        detectTapGestures { p ->
            val x=p.x/size.width*100; val y=p.y/size.height*100
            val target=(cats+props).filter { abs(it.x-x)<(if(it.kind in listOf("white","black")) 15 else 12) && abs(it.y-y)<(if(it.kind in listOf("white","black")) 25 else 13) }.minByOrNull { (it.x-x).pow(2)+(it.y-y).pow(2) }
            target?.let {
                val t=System.currentTimeMillis()
                events[it.kind]=t
                if(it.kind=="lamp") lamp=!lamp
                if(it.kind=="food") cats.forEach { c -> events[c.kind]=t }
                if(it.kind=="yarn") events["white"]=t
            }
        }
    }) {
        val sx=size.width/100f; val sy=size.height/100f
        scale(sx,sy,pivot=Offset.Zero) {
            fun line(a:Offset,b:Offset,c:Color=ink,w:Float=.65f)=drawLine(c,a,b,w,StrokeCap.Round)
            fun oval(x:Float,y:Float,w:Float,h:Float,c:Color,outline:Boolean=true) {
                drawOval(c,Offset(x,y),Size(w,h))
                if(outline) drawOval(ink,Offset(x,y),Size(w,h),style=Stroke(.65f))
            }
            fun rect(x:Float,y:Float,w:Float,h:Float,c:Color=paper) {
                drawRect(c,Offset(x,y),Size(w,h));drawRect(ink,Offset(x,y),Size(w,h),style=Stroke(.65f))
            }
            fun age(k:String)= (now-(events[k]?:0L)).coerceAtLeast(0L)
            fun motion(k:String):Float { val a=age(k);return if(a<1000) sin(a/1000f*PI.toFloat()*4)*(1-a/1000f) else 0f }
            drawOval(ink.copy(alpha=.08f),Offset(5f,84f),Size(90f,12f))
            for(p in props.filter { it.kind!="food" }) {
                val m=motion(p.kind)
                translate(p.x,p.y) { rotate(m*8,Offset.Zero) {
                    when(p.kind) {
                        "window" -> { rect(-12f,-14f,24f,28f,Color(0xFF22232C));drawCircle(gold,4f,Offset(3f,-7f));drawCircle(Color(0xFF22232C),3.6f,Offset(5f,-8.5f)); for(i in 0..4) drawCircle(Color.White.copy(alpha=if(age("window")<1000) .5f+abs(m)*.5f else .8f),.35f,Offset(-8f+i*4f,3f+(i%2)*5f));line(Offset(-12f,0f),Offset(12f,0f)); if(duo){rect(-13f,-14f,4f+m,28f);rect(9f-m,-14f,4f+m,28f)} }
                        "lamp" -> { line(Offset(0f,-20f),Offset(0f,-5f)); val shade=Path().apply{moveTo(-9f,3f);quadraticBezierTo(0f,-15f,9f,3f);close()};drawPath(shade,if(lamp) gold else paper);drawPath(shade,ink,style=Stroke(.7f));if(lamp) for(i in -1..1) line(Offset(i*4f,6f),Offset(i*6f,11f),gold,1f) }
                        "books" -> for(i in 0..2) { rect(-9f+i, -3f-i*4,18f-i*2,3.5f,if(i==1) gold else paper);line(Offset(-5f,-1f-i*4),Offset(5f,-1f-i*4)) }
                        "cup" -> { oval(5f,-3f,5f,6f,paper);rect(-5f,-5f,11f,10f);oval(-5f,-7f,11f,4f,gold);for(i in 0..1) drawArc(ink,90f,180f,false,Offset(-2f+i*3,-15f-abs(m)*3),Size(3f,6f),style=Stroke(.5f)) }
                        "yarn" -> { translate(m*8,0f){oval(-7f,-7f,14f,14f,gold);for(i in -2..2) line(Offset(i*2f,-5f),Offset(-i*2f,5f));line(Offset(-6f,4f),Offset(-12f,8f))} }
                        "fish" -> { translate(0f,-abs(m)*6){oval(-8f,-3f,12f,6f,gold);val tail=Path().apply{moveTo(3f,0f);lineTo(8f,-4f);lineTo(8f,4f);close()};drawPath(tail,gold);drawPath(tail,ink,style=Stroke(.6f));drawCircle(ink,.6f,Offset(-5f,-1f))} }
                        "frame" -> {rect(-6f,-6f,12f,12f);drawCircle(gold,2f);for(i in -1..1)drawCircle(gold,.9f,Offset(i*2f,-3f))}
                        "box" -> {rect(-9f,-4f,18f,12f,gold);line(Offset(0f,-4f),Offset(0f,8f));line(Offset(-9f,-4f),Offset(-13f,-9f-m*4));line(Offset(9f,-4f),Offset(13f,-9f-m*4))}
                        "cushion" -> oval(-10f,-7f+abs(m)*2,20f,14f-abs(m)*3,paper)
                    }
                } }
            }
            for(c in cats) {
                val black=c.kind=="black";val awake=age(c.kind)<(if(black) 3000 else 2000)
                val fur=if(black) Color(0xFF111111) else Color(0xFFFFFCF6)
                val face=if(black) Color(0xFFF8F3EA) else Color(0xFF242120)
                val outline=if(black && dark) ink else Color(0xFF242120)
                translate(c.x,c.y-(if(awake&&!black) abs(motion(c.kind))*2 else 0f)) {
                    val k=if(duo) .83f else 1f
                    scale(k,k,Offset.Zero) {
                        val tail=Path().apply{moveTo(9f,18f);quadraticBezierTo(24f,28f,23f,17f)}
                        drawPath(tail,outline,style=Stroke(4f,cap=StrokeCap.Round));drawPath(tail,fur,style=Stroke(2.7f,cap=StrokeCap.Round))
                        val body=Path().apply{moveTo(-8f,-8f);cubicTo(-14f,4f,-15f,19f,-10f,25f);quadraticBezierTo(-6f,29f,-3f,23f);lineTo(2f,23f);quadraticBezierTo(7f,29f,11f,25f);cubicTo(16f,16f,12f,0f,8f,-8f);close()}
                        drawPath(body,fur);drawPath(body,outline,style=Stroke(.8f))
                        for(i in listOf(-1f,1f)) drawArc(face,if(i<0) 70f else -70f,170f,false,Offset(i*5f-2f,1f),Size(4f,14f),style=Stroke(.6f))
                        val head=Path().apply{moveTo(-11f,-15f);lineTo(-12f,-29f);lineTo(-4f,-23f);quadraticBezierTo(0f,-25f,5f,-23f);lineTo(12f,-29f);lineTo(13f,-15f);cubicTo(18f,-2f,-17f,-2f,-11f,-15f);close()}
                        drawPath(head,fur);drawPath(head,outline,style=Stroke(.8f))
                        for(i in listOf(-1f,1f)) {
                            val x=i*5f
                            if(awake&&!black){drawCircle(face,2.7f,Offset(x,-15f),style=Stroke(.65f));drawCircle(face,.9f,Offset(x,-15f))}
                            else if(awake){oval(x-2.7f,-16f,5.4f,2.5f,face,false);drawCircle(fur,.9f,Offset(x,-15.5f))}
                            else drawArc(face,0f,180f,false,Offset(x-2.6f,-17f),Size(5.2f,3f),style=Stroke(.7f,cap=StrokeCap.Round))
                            line(Offset(i*10f,-11f),Offset(i*17f,-13f),outline);line(Offset(i*10f,-9f),Offset(i*16f,-7f),outline)
                        }
                        drawCircle(face,.9f,Offset(0f,-10f))
                        if(awake&&!black) drawOval(face,Offset(-2f,-8f),Size(4f,3f),style=Stroke(.65f)) else {line(Offset(0f,-9f),Offset(-1.4f,-7.5f),face);line(Offset(0f,-9f),Offset(1.4f,-7.5f),face)}
                        if(!awake) {val r=1.6f+.65f*sin(now%2800/2800f*2*PI.toFloat()+if(black) 1.7f else 0f);drawCircle(Color(0x887AC6DE),r,Offset(-r-1,-9f));drawCircle(face.copy(alpha=.65f),r,Offset(-r-1,-9f),style=Stroke(.35f));drawCircle(Color.White.copy(alpha=.8f),.4f,Offset(-r-1.5f,-9.6f))}
                    }
                }
            }
            if(duo) {line(Offset(35f,87f),Offset(32f,96f),ink,2f);line(Offset(69f,87f),Offset(72f,96f),ink,2f);oval(28f,78f,48f,12f,paper);oval(43f,79f,18f,7f,gold);oval(48f,80f,8f,4f,ink,false)}
        }
    }
}

private data class ArtHit(val id: String, val x: Float, val y: Float, val w: Float, val h: Float)
@Composable
private fun KkomiArtwork(art: ImageBitmap, theme: FolderTheme, modifier: Modifier) {
    val duo = theme == FolderTheme.KKOMI_DUO
    val dark = theme == FolderTheme.KKODOL
    val hits = remember(theme) { when {
        duo -> listOf(ArtHit("white",.37f,.60f,.22f,.23f),ArtHit("black",.64f,.61f,.23f,.23f),ArtHit("window",.21f,.34f,.35f,.28f),ArtHit("frame",.78f,.30f,.12f,.12f),ArtHit("books",.92f,.45f,.17f,.16f),ArtHit("box",.16f,.80f,.25f,.18f),ArtHit("cushion",.89f,.74f,.22f,.18f),ArtHit("cup",.90f,.86f,.15f,.13f),ArtHit("food",.51f,.81f,.24f,.12f))
        dark -> listOf(ArtHit("black",.49f,.57f,.29f,.25f),ArtHit("window",.84f,.25f,.20f,.30f),ArtHit("frame",.19f,.37f,.20f,.15f),ArtHit("books",.21f,.77f,.29f,.13f),ArtHit("cup",.23f,.66f,.15f,.12f),ArtHit("fish",.26f,.90f,.22f,.10f),ArtHit("lamp",.84f,.64f,.30f,.38f))
        else -> listOf(ArtHit("white",.53f,.53f,.28f,.25f),ArtHit("lamp",.84f,.28f,.22f,.22f),ArtHit("yarn",.25f,.83f,.22f,.16f),ArtHit("cup",.86f,.85f,.18f,.18f))
    } }
    val edge = remember(art) { art.toPixelMap()[art.width / 2, 0] }
    val events = remember(theme) { mutableStateMapOf<String, Long>() }
    var lampOn by remember(theme) { mutableStateOf(true) }
    var tapPoint by remember(theme) { mutableStateOf(Offset.Zero) }
    var tapTime by remember(theme) { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(theme) { while(true) { now = System.currentTimeMillis(); delay(40) } }
    Canvas(modifier.pointerInput(theme, art) {
        detectTapGestures { p ->
            tapPoint= p; tapTime=System.currentTimeMillis()
            val factor = min(size.width.toFloat()/art.width,size.height.toFloat()/art.height)
            val w=art.width*factor; val h=art.height*factor
            val x=(p.x-(size.width-w)/2)/w; val y=(p.y-(size.height-h))/h
            hits.filter { abs(x-it.x)<it.w/2 && abs(y-it.y)<it.h/2 }.minByOrNull { (x-it.x).pow(2)+(y-it.y).pow(2) }?.let {
                val t=System.currentTimeMillis();events[it.id]=t
                if(it.id=="lamp") lampOn=!lampOn
                if(it.id=="food"){events["white"]=t;events["black"]=t}
            }
        }
    }) {
        val factor=min(size.width/art.width,size.height/art.height)
        drawRect(edge)
        val w=art.width*factor;val h=art.height*factor
        translate((size.width-w)/2,size.height-h) {
            drawImage(art,dstSize=IntSize(w.toInt().coerceAtLeast(1),h.toInt().coerceAtLeast(1)))
            val unit=w/540f
            fun point(x:Float,y:Float)=Offset((x-13f)/519f*w,y/644f*h)
            if(!duo && !lampOn) {
                if(dark) {
                    val beam=Path().apply { val a=point(396f,344f);moveTo(a.x,a.y);val b=point(460f,371f);lineTo(b.x,b.y);val c=point(443f,518f);lineTo(c.x,c.y);val d=point(366f,518f);lineTo(d.x,d.y);val e=point(347f,410f);lineTo(e.x,e.y);close() }
                    drawPath(beam,Color(0xFF292929).copy(alpha=.65f))
                } else {
                    for(x in listOf(426f,456f,484f)) drawCircle(edge,13f*unit,point(x,232f))
                }
            }
            for(hit in hits) {
                val age=(now-(events[hit.id]?:0L)).coerceAtLeast(0L)
                if(hit.id=="white" || hit.id=="black") {
                    if(age < if(hit.id=="white") 2000L else 3000L) {
                        val black=hit.id=="black"
                        // Coordinates measured on the supplied 540/542 x 644 originals.
                        val ow=if(dark) 542f else 540f
                        val left=(ow*.025f).toInt()
                        val cropped=ow-left-(ow*.015f).toInt()
                        fun p(x:Float,y:Float)=Offset((x-left)/cropped*w,y/644f*h)
                        val pixels=art.toPixelMap()
                        fun sample(x:Int,y:Int)=pixels[(x-left).coerceIn(0,art.width-1),y.coerceIn(0,art.height-1)]
                        val z=when { duo && black -> floatArrayOf(365f,278f,403f,314f); duo -> floatArrayOf(234f,280f,272f,316f); dark -> floatArrayOf(310f,230f,351f,270f); else -> floatArrayOf(146f,251f,192f,313f) }
                        val z0=p(z[0],z[1]);val z1=p(z[2],z[3])
                        drawRect(sample(z[0].toInt()-3,z[1].toInt()),z0,Size(z1.x-z0.x,z1.y-z0.y))
                        val face=when { duo && black -> floatArrayOf(318f,390f,361f,390f,280f,396f,329f,423f,295f,403f,305f,420f); duo -> floatArrayOf(183f,383f,226f,383f,138f,387f,190f,414f,160f,392f,174f,411f); dark -> floatArrayOf(235f,354f,289f,351f,189f,360f,244f,389f,204f,364f,222f,386f); else -> floatArrayOf(251f,342f,302f,340f,196f,343f,257f,375f,219f,345f,235f,374f) }
                        val fur=sample(if(duo) (if(black) 340 else 204) else if(dark) 260 else 275,if(duo) 430 else 400)
                        val bg=sample(face[4].toInt()-5,face[5].toInt())
                        val ink=if(black) Color(0xFFF8F2E9) else Color(0xFF242120)
                        val unit=w/cropped
                        // Mask only the bubble silhouette, not a rectangular cheek patch.
                        val bubble=Path().apply {
                            val a=p(face[4],face[5]+12);moveTo(a.x,a.y)
                            val b=p(face[4]+2,face[5]-3);val c=p(face[8],face[5]+2);quadraticBezierTo(b.x,b.y,c.x,c.y)
                            val d=p(face[6],face[5]+8);lineTo(d.x,d.y)
                            val e=p(face[4]+15,face[7]+3);quadraticBezierTo(e.x,e.y,a.x,a.y);close()
                        }
                        drawPath(bubble,bg)
                        val cheek=Path().apply {
                            val a=p(face[8],face[5]);moveTo(a.x,a.y)
                            val b=p(face[8]-4,face[9]+8);val c=p(face[10],face[11]);quadraticBezierTo(b.x,b.y,c.x,c.y)
                            val d=p(face[6]+2,face[11]);lineTo(d.x,d.y);val e=p(face[6]+2,face[5]);lineTo(e.x,e.y);close()
                        }
                        clipPath(bubble) { drawPath(cheek,fur) }
                        val contour=Path().apply {val a=p(face[8],face[5]);moveTo(a.x,a.y);val b=p(face[8]-4,face[9]+8);val c=p(face[10],face[11]);quadraticBezierTo(b.x,b.y,c.x,c.y)}
                        drawPath(contour,ink,style=Stroke(3f*unit,cap=StrokeCap.Round))
                        for(i in 0..1){
                            val c=p(face[i*2],face[i*2+1])
                            drawOval(fur,Offset(c.x-16*unit,c.y-8*unit),Size(32*unit,17*unit))
                            if(black){drawOval(ink,Offset(c.x-12*unit,c.y-4*unit),Size(24*unit,8*unit));drawCircle(fur,3.5f*unit,c)}
                            else {drawCircle(ink,10*unit,c,style=Stroke(2.5f*unit));drawCircle(ink,3.5f*unit,c)}
                        }

                    } else {
                        val black=hit.id=="black"
                        val pos=when { duo && black -> point(294f,408f);duo -> point(153f,400f);dark -> point(205f,374f);else -> point(214f,358f) }
                        val pulse=(sin(now%2800/2800f*2*PI.toFloat())+1f)/2f
                        drawCircle(Color.White.copy(alpha=.12f+.18f*pulse), (4f+3f*pulse)*unit,pos-Offset(3f*unit,3f*unit))
                    }
                } else if(age<900L) {
                    // The artwork is a flattened bitmap. Never rotate rectangular
                    // patches: they cut silhouettes and duplicate adjacent objects.
                    val progress=age/900f
                    val center=Offset(hit.x*w,hit.y*h)
                    val radius=w*(.025f+.045f*progress)
                    val tint=if(dark) Color(0xFFFFE2A8) else Color(0xFFB88A56)
                    drawCircle(tint.copy(alpha=.45f*(1f-progress)),radius,center,style=Stroke((w*.003f).coerceAtLeast(1f)))
                    if(hit.id=="cup") {
                        val base=when { duo -> point(480f,522f);dark -> point(128f,401f);else -> point(461f,504f) }
                        for(j in 0..2) {
                            val x=base.x+(j-1)*9f*unit
                            val y=base.y-(12f+progress*36f+j*5f)*unit
                            val steam=Path().apply {moveTo(x,y);quadraticBezierTo(x+8f*unit,y-7f*unit,x,y-16f*unit)}
                            drawPath(steam,tint.copy(alpha=(1f-progress)*.75f),style=Stroke(2f*unit,cap=StrokeCap.Round))
                        }
                    }
                    if(hit.id=="window") {
                        for(j in 0..4) {
                            val p=center+Offset((j-2)*13f*unit,((j%2)*2-1)*24f*unit)
                            val r=(2f+5f*sin(progress*PI.toFloat()))*unit
                            drawLine(tint,p-Offset(r,0f),p+Offset(r,0f),unit)
                            drawLine(tint,p-Offset(0f,r),p+Offset(0f,r),unit)
                        }
                    }

                }
            }
        }
        val elapsed=now-tapTime
        if(elapsed in 0L..650L) {
            val progress=elapsed/650f
            val radius=size.width*(.015f+.14f*progress)
            val tint=if(dark) Color(0xFFFFE3AA) else Color(0xFFC18B48)
            val alpha=(1f-progress).coerceIn(0f,1f)
            drawCircle(tint.copy(alpha=alpha*.65f),radius,tapPoint,style=Stroke((size.width*.005f).coerceAtLeast(1f)))
            for(j in 0..11) {
                val angle=j*2*PI.toFloat()/12
                val distance=radius*(if(j%2==0) 1.2f else .8f)
                val center=tapPoint+Offset(cos(angle)*distance,sin(angle)*distance)
                drawCircle(tint.copy(alpha=alpha),size.width*.009f*alpha,center)
            }
        }
    }
}
