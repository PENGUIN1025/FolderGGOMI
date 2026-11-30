package com.aggro1025.jeopda.ui.folder

import android.graphics.BitmapFactory
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.*

private data class CatProp(val kind: String, val x: Float, val y: Float)
@Composable
internal fun KkomiRoom(theme: FolderTheme, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val artwork = remember(theme, context) {
        runCatching { context.assets.open(theme.id + "_final.webp").use { BitmapFactory.decodeStream(it)?.let { bitmap ->
            bitmap.asImageBitmap()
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
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(theme, lifecycle) { lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) { while(true) { now = System.currentTimeMillis(); delay(40) } } }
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
        duo -> listOf(ArtHit("white",.37f,.65f,.22f,.35f),ArtHit("black",.64f,.66f,.23f,.35f),ArtHit("window",.21f,.34f,.35f,.28f),ArtHit("frame",.78f,.30f,.12f,.12f),ArtHit("books",.92f,.45f,.17f,.16f),ArtHit("box",.16f,.80f,.25f,.18f),ArtHit("cushion",.89f,.74f,.22f,.18f),ArtHit("cup",.90f,.86f,.19f,.17f),ArtHit("food",.51f,.81f,.24f,.12f))
        dark -> listOf(ArtHit("black",.49f,.64f,.29f,.39f),ArtHit("window",.84f,.25f,.20f,.30f),ArtHit("frame",.19f,.37f,.20f,.15f),ArtHit("books",.21f,.77f,.29f,.13f),ArtHit("cup",.23f,.66f,.15f,.12f),ArtHit("fish",.26f,.90f,.22f,.10f),ArtHit("lamp",.84f,.64f,.30f,.38f))
        else -> listOf(ArtHit("white",.53f,.60f,.38f,.46f),ArtHit("lamp",.84f,.27f,.26f,.25f),ArtHit("yarn",.25f,.79f,.22f,.19f),ArtHit("cup",.87f,.82f,.23f,.25f))
    } }
    val trim = if (duo || dark) (art.width * .018f).toInt() else 0
    val visibleWidth = art.width - trim
    val pixels = remember(art) { art.toPixelMap() }
    val edge = pixels[art.width / 2, 0]
    // Prepare a cached mask containing only warm lamp-ray pixels.
    val lampRays = remember(art, duo, dark) {
        if (duo || dark) emptyList<Triple<Int,Int,Color>>() else buildList {
            for (y in (art.height*.329f).toInt() until (art.height*.395f).toInt())
                for (x in (art.width*.765f).toInt() until (art.width*.925f).toInt()) {
                    val c=pixels[x,y]
                    if(c.red>.65f && c.red-c.blue>.10f && c.green-c.blue>.035f)
                        add(Triple(x,y,pixels[(art.width*.72f).toInt(),y]))
                }
        }
    }

    val events = remember(theme) { mutableStateMapOf<String, Long>() }
    var lampOn by remember(theme) { mutableStateOf(true) }
    val lampBrightness by androidx.compose.animation.core.animateFloatAsState(if(lampOn) 1f else 0f, animationSpec=androidx.compose.animation.core.tween(200), label="catLamp")
    val gazes = remember(theme) { mutableStateMapOf<String, Offset>() }
    var stroking by remember(theme) { mutableStateOf<String?>(null) }
    var tapPoint by remember(theme) { mutableStateOf(Offset.Zero) }
    var tapTime by remember(theme) { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var ambientStart by remember(theme) { mutableLongStateOf(System.currentTimeMillis()) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(theme, ambientStart, lifecycle) {
        lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            while(true) {
                now = System.currentTimeMillis()
                if(now-ambientStart>=11500L) break
                delay(33)
            }
        }
    }
    fun lookAt(x: Float, y: Float, t: Long) {
        events.remove("mutualGaze")
        for(cat in hits.filter { it.id=="white" || it.id=="black" }) {
            val eye=when {
                duo && cat.id=="black" -> Offset(.622f,.591f)
                duo -> Offset(.3785f,.5795f)
                dark -> Offset(.4855f,.548f)
                else -> Offset(.5085f,.489f)
            }
            val dx=(x-eye.x)*8f; val dy=(y-eye.y)*6f
            val length=sqrt(dx*dx+dy*dy).coerceAtLeast(1f)
            gazes[cat.id]=Offset(dx/length,dy/length)
            events[cat.id]=t
        }
    }
    val dragModifier = Modifier.pointerInput(theme, art) {
        fun petAt(p: Offset) {
            val factor=min(size.width.toFloat()/visibleWidth,size.height.toFloat()/art.height)
            val x=(p.x-((size.width-visibleWidth*factor)/2-trim*factor))/(art.width*factor)
            val y=(p.y-(size.height-art.height*factor))/(art.height*factor)
            val cat=hits.filter { (it.id=="white" || it.id=="black") && abs(x-it.x)<it.w*.65f && abs(y-it.y)<it.h*.65f }.minByOrNull { (x-it.x).pow(2)+(y-it.y).pow(2) }
            val t=System.currentTimeMillis()
            lookAt(x,y,t)
            ambientStart=t; now=t
            stroking=cat?.id
            if(cat!=null) {
                stroking=cat.id; events[cat.id]=t; events["pet:"+cat.id]=t
                if(duo && t-(events["pet:"+(if(cat.id=="white") "black" else "white")]?:0L)<4000L) events["bond"]=t
                ambientStart=t; now=t
            }
        }
        detectDragGestures(onDragStart={ petAt(it) }, onDragEnd={ stroking=null }, onDragCancel={ stroking=null }) { change, _ ->
            petAt(change.position)
        }
    }
    Canvas(modifier.then(dragModifier).pointerInput(theme, art) {
        fun react(p: Offset, kind: String) {
            tapPoint= p; tapTime=System.currentTimeMillis(); ambientStart=tapTime; now=tapTime
            val factor = min(size.width.toFloat()/visibleWidth,size.height.toFloat()/art.height)
            val w=art.width*factor; val h=art.height*factor
            val x=(p.x-((size.width-visibleWidth*factor)/2-trim*factor))/w; val y=(p.y-(size.height-h))/h
            lookAt(x,y,tapTime)
            hits.filter { abs(x-it.x)<it.w/2 && abs(y-it.y)<it.h/2 }.minByOrNull { (x-it.x).pow(2)+(y-it.y).pow(2) }?.let {
                val t=System.currentTimeMillis();events[it.id]=t
                if(it.id=="lamp") lampOn=!lampOn
                if(it.id=="food"){events["white"]=t;events["black"]=t; gazes["white"]=Offset(.5f,.8f); gazes["black"]=Offset(-.5f,.8f); events["food:black"]=t }
                if(it.id=="yarn") { events["white"]=t; gazes["white"]=Offset(-.8f,.65f) }
                if(it.id=="fish") { events["black"]=t; gazes["black"]=Offset(-.8f,.65f); events["food:black"]=t }
                if(it.id=="white" || it.id=="black") {
                    events["$kind:${it.id}"]=t
                    if(duo && kind=="double") {
                        events["white"]=t; events["black"]=t
                        gazes["white"]=Offset(1f,0f); gazes["black"]=Offset(-1f,0f)
                        events["mutualGaze"]=t
                    }
                    if(duo && kind=="pet" && t-(events["pet:"+(if(it.id=="white") "black" else "white")]?:0L)<4000L) events["bond"]=t
                }
            }
        }
        detectTapGestures(onTap = { react(it, "tap") }, onDoubleTap = { react(it, "double") }, onLongPress = { react(it, "pet") })
    }) {
        val factor=min(size.width/visibleWidth,size.height/art.height)
        drawRect(edge)
        val w=art.width*factor;val h=art.height*factor
        translate(((size.width-visibleWidth*factor)/2-trim*factor),size.height-h) {
            drawImage(art,srcOffset=androidx.compose.ui.unit.IntOffset(trim,0),srcSize=IntSize(visibleWidth,art.height),dstOffset=androidx.compose.ui.unit.IntOffset((trim*factor).toInt(),0),dstSize=IntSize((visibleWidth*factor).toInt().coerceAtLeast(1),h.toInt().coerceAtLeast(1)))
            val unit=w/540f
            
            val ambientAge=(now-ambientStart).coerceAtLeast(0L)
            val seconds=ambientAge/1000f
            val ambient=((11500L-ambientAge)/1500f).coerceIn(0f,1f)
            val brightness=lampBrightness
            val warm=Color(0xFFFFD58A)
            if(ambient>0f) {
                if(!dark && !duo && brightness>0f) {
                    // Dust motes drift below the pendant lamp, not over the cat.
                    for(j in 0..7) {
                        val phase=(seconds*.15f+j*.137f)%1f
                        val x=(.76f+j*.021f+.009f*sin(seconds*1.2f+j))*w
                        val y=(.35f+phase*.24f)*h
                        val a=sin(phase*PI.toFloat())*.65f*ambient*brightness
                        drawCircle(Color(0xFFB98A49).copy(alpha=a), (1.4f+j%3*.6f)*unit,Offset(x,y))
                    }
                }
                if(dark || duo) {
                    val window=hits.first { it.id=="window" }
                    val tint=if(dark) Color(0xFFFFE8B5) else Color(0xFFC49B61)
                    for(j in 0..5) {
                        val c=Offset((window.x+(j%3-1)*window.w*.23f)*w,(window.y+(j/3-.5f)*window.h*.38f)*h)
                        val pulse=(.5f+.5f*sin(seconds*2.1f+j*1.7f))
                        val radius=(1.5f+3.8f*pulse)*unit
                        val color=tint.copy(alpha=pulse*.85f*ambient)
                        drawLine(color,c-Offset(radius,0f),c+Offset(radius,0f),unit,StrokeCap.Round)
                        drawLine(color,c-Offset(0f,radius),c+Offset(0f,radius),unit,StrokeCap.Round)
                    }
                    if(dark && seconds in 3f..4.2f) {
                        val p=(seconds-3f)/1.2f
                        val c=Offset((window.x-window.w*.28f+p*window.w*.50f)*w,(window.y-window.h*.24f+p*window.h*.35f)*h)
                        drawLine(tint.copy(alpha=sin(p*PI.toFloat())*.8f*ambient),c-Offset(13f*unit,9f*unit),c,2f*unit,StrokeCap.Round)
                    }
                    if(duo) {
                        for(j in 0..5) {
                            val phase=(seconds*.12f+j*.17f)%1f
                            val c=Offset((.12f+j*.13f+.012f*sin(seconds+j))*w,(.22f+phase*.19f)*h)
                            drawCircle(warm.copy(alpha=sin(phase*PI.toFloat())*.48f*ambient),2f*unit,c)
                        }
                    }
                }
                // Floating sleep dots supplement the existing Zzz without masking artwork.
                for(cat in hits.filter { it.id=="white" || it.id=="black" }) {
                    val wake=now-(events[cat.id]?:0L)
                    if(wake >= (if(cat.id=="white") 5000L else 6000L)) {
                        val phase=(seconds*.40f+(if(cat.id=="black") .5f else 0f))%1f
                        val c=Offset((cat.x-.08f)*w,(cat.y-cat.h*.52f-phase*.035f)*h)
                        val tint=if(dark) Color(0xFFFFE8B5) else Color(0xFFB88A56)
                        for(j in 0..2) drawCircle(tint.copy(alpha=sin(phase*PI.toFloat())*.5f*ambient),(1.2f+j*.55f)*unit,c+Offset(j*5f*unit,-j*5f*unit))
                    }
                }
            }
            if(!duo && !dark && brightness<1f) {
                val dx=w/art.width; val dy=h/art.height
                for((px,py,bg) in lampRays)
                    drawRect(bg.copy(alpha=1f-brightness),Offset(px*dx,py*dy),Size(dx,dy))
            }
            if(!duo && brightness>0f) {
                val c=if(dark) Offset(.79f*w,.55f*h) else Offset(.84f*w,.31f*h)
                val radius=w*.12f
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFFD58A).copy(alpha=(.22f+.07f*ambient*sin(seconds*1.7f))*brightness),Color.Transparent),c,radius),radius,c)
            }
            val manualCupAge=now-(events["cup"]?:0L)
            val autoCup=manualCupAge !in 0L..2800L
            val cupAge=if(!autoCup) manualCupAge else if(ambient>0f) ambientAge%4500L else Long.MAX_VALUE
            if(cupAge in 0L..2800L) {
                val cup=hits.first { it.id=="cup" }
                val base=Offset(cup.x*w,(cup.y-cup.h*.25f)*h)
                val tint=if(dark) Color(0xFFFFEBD0) else Color(0xFF8D7965)
                for(j in 0..2) {
                    val phase=(cupAge-j*260L)/2200f
                    if(phase in 0f..1f) {
                        val x=base.x+(j-1)*8f*unit+sin(phase*6f+j)*5f*unit
                        val y=base.y-(10f+phase*66f)*unit
                        val steam=Path().apply {moveTo(x,y);cubicTo(x-9f*unit,y-6f*unit,x+10f*unit,y-12f*unit,x,y-23f*unit)}
                        drawPath(steam,tint.copy(alpha=sin(phase*PI.toFloat())*.8f*(if(autoCup) ambient else 1f)),style=Stroke(2.5f*unit,cap=StrokeCap.Round))
                    }
                }
            }
            val bondAge=now-(events["bond"]?:0L)
            if(duo && bondAge in 0L..2500L) {
                val p=bondAge/2500f
                val c=Offset(.51f*w,(.43f-.07f*p)*h)
                val r=10f*unit
                val heart=Path().apply { moveTo(c.x,c.y+r); cubicTo(c.x-2*r,c.y-r,c.x-r,c.y-2*r,c.x,c.y-r*.5f); cubicTo(c.x+r,c.y-2*r,c.x+2*r,c.y-r,c.x,c.y+r); close() }
                drawPath(heart,Color(0xFFE28A91).copy(alpha=1f-p))
            }
            for(hit in hits) {
                val age=(now-(events[hit.id]?:0L)).coerceAtLeast(0L)
                if(hit.id=="white" || hit.id=="black") {
                    if(age < (if(hit.id=="white") 5000L else 6000L)) {
                        val black=hit.id=="black"
                        // A small floating reaction, independent of the cat silhouette.
                        val reaction=Offset(hit.x*w,(hit.y-hit.h*.60f)*h)
                        val fade=(1f-age/(if(black) 6000f else 5000f)).coerceIn(0f,1f)
                        val accent=if(dark) Color(0xFFFFE2A8) else Color(0xFFB88A56)
                        if(!black && !(stroking==hit.id || (now-(events["pet:"+hit.id]?:0L)) in 0L..3000L)) {
                            drawLine(accent.copy(alpha=fade),reaction-Offset(0f,9*unit),reaction+Offset(0f,3*unit),3*unit,StrokeCap.Round)
                            drawCircle(accent.copy(alpha=fade),1.8f*unit,reaction+Offset(0f,8*unit))
                        }
                        // Restore the original localized eye reaction; keep the silhouette intact.
                        val xy=when { duo && black -> floatArrayOf(.582f,.593f,.662f,.589f);duo -> floatArrayOf(.337f,.580f,.420f,.579f);dark -> floatArrayOf(.437f,.550f,.534f,.546f);else -> floatArrayOf(.459f,.490f,.558f,.488f) }
                        val fur=pixels[(xy[0]*art.width).toInt(),((xy[1]-.018f)*art.height).toInt()]
                        val ink=if(black) Color(0xFFF8F2E9) else Color(0xFF242120)
                        for(j in 0..1) {
                            val c=Offset(xy[j*2]*w,xy[j*2+1]*h)
                            drawOval(fur,c-Offset(19*unit,9*unit),Size(38*unit,18*unit))
                            run {
                                val petting=stroking==hit.id || (now-(events["pet:"+hit.id]?:0L)) in 0L..1200L
                                val blink=if(black) age in 2400L..2580L || age in 4700L..4880L else age in 1800L..1940L || age in 3500L..3640L
                                if(petting || blink) {
                                    val lid=Path().apply { moveTo(c.x-10*unit,c.y); quadraticBezierTo(c.x,c.y+9*unit,c.x+10*unit,c.y) }
                                    drawPath(lid,ink,style=Stroke(2.5f*unit,cap=StrokeCap.Round))
                                } else if(black) {
                                    val food=(now-(events["food:black"]?:0L)) in 0L..3000L
                                    val mutual=duo && (now-(events["mutualGaze"]?:0L)) in 0L..3000L
                                    val eyeH=if(food || mutual) 16f else 8f
                                    drawOval(ink,c-Offset(12*unit,eyeH*unit/2),Size(24*unit,eyeH*unit))
                                    drawCircle(fur,3*unit,c+(gazes[hit.id]?:Offset.Zero)*((if(mutual) 6f else 3f)*unit))
                                } else {
                                    drawCircle(ink,10*unit,c,style=Stroke(2.5f*unit))
                                    drawCircle(ink,3.5f*unit,c+(gazes[hit.id]?:Offset.Zero)*((if(duo && (now-(events["mutualGaze"]?:0L)) in 0L..3000L) 6f else 4f)*unit))
                                }
                            }
                        }
                        // Additional floating reactions do not modify the bitmap.
                        val petAge=now-(events["pet:"+hit.id]?:0L)
                        val doubleAge=now-(events["double:"+hit.id]?:0L)
                        val pet=petAge in 0L..3000L
                        val surprised=doubleAge in 0L..2000L
                        val p=(age/(if(black) 6000f else 5000f)).coerceIn(0f,1f)
                        for(j in 0..2) {
                            val c=reaction+Offset((j-1)*22f*unit,-(12f+p*38f+j%2*9f)*unit)
                            val r=(5f+j%2*2f)*unit
                            val color=(if(pet || !black) Color(0xFFE28A91) else accent).copy(alpha=fade*.9f)
                            if(pet || (!black && !surprised)) {
                                val heart=Path().apply { moveTo(c.x,c.y+r); cubicTo(c.x-2*r,c.y-r,c.x-r,c.y-2*r,c.x,c.y-r*.5f); cubicTo(c.x+r,c.y-2*r,c.x+2*r,c.y-r,c.x,c.y+r); close() }
                                drawPath(heart,color)
                            } else {
                                drawLine(color,c-Offset(r,0f),c+Offset(r,0f),2f*unit,StrokeCap.Round)
                                if(surprised) drawLine(color,c-Offset(0f,r),c+Offset(0f,r),2f*unit,StrokeCap.Round)
                            }
                        }
                    }
                } else if(age<1400L) {
                    // The artwork is a flattened bitmap. Never rotate rectangular
                    // patches: they cut silhouettes and duplicate adjacent objects.
                    val progress=age/1400f
                    val center=Offset(hit.x*w,hit.y*h)
                    val radius=w*(.025f+.045f*progress)
                    val tint=if(dark) Color(0xFFFFE2A8) else Color(0xFFB88A56)
                    drawCircle(tint.copy(alpha=.45f*(1f-progress)),radius,center,style=Stroke((w*.003f).coerceAtLeast(1f)))
                    if(hit.id in listOf("frame","books","box","cushion","fish","yarn","food")) {
                        for(j in 0..4) {
                            val c=center+Offset((j-2)*w*.025f,-h*(.025f+progress*.09f)+(j%2)*h*.018f)
                            val color=tint.copy(alpha=(1f-progress)*.85f)
                            val r=w*.012f
                            if(hit.id=="cushion" || hit.id=="food") {
                                val heart=Path().apply {moveTo(c.x,c.y+r);cubicTo(c.x-2*r,c.y-r,c.x-r,c.y-2*r,c.x,c.y-r*.5f);cubicTo(c.x+r,c.y-2*r,c.x+2*r,c.y-r,c.x,c.y+r);close()}
                                drawPath(heart,color)
                            } else {
                                drawLine(color,c-Offset(r,0f),c+Offset(r,0f),unit,StrokeCap.Round)
                                drawLine(color,c-Offset(0f,r),c+Offset(0f,r),unit,StrokeCap.Round)
                            }
                        }
                    }
                    if(hit.id=="lamp") {
                        val c=if(dark) Offset(.79f*w,.55f*h) else Offset(.825f*w,.30f*h)
                        drawCircle(tint.copy(alpha=(1f-progress)*.5f),w*(.035f+.05f*progress),c,style=Stroke(unit*2))
                    }
                    if(hit.id=="window") {
                        for(j in 0..4) {
                            val p=center+Offset((j-2)*13f*unit,((j%2)*2-1)*24f*unit)
                            val r=(2f+5f*sin(progress*PI.toFloat()))*unit
                            drawLine(tint.copy(alpha=1f-progress),p-Offset(r,0f),p+Offset(r,0f),unit)
                            drawLine(tint.copy(alpha=1f-progress),p-Offset(0f,r),p+Offset(0f,r),unit)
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
