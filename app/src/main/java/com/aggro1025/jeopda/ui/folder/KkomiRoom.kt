package com.aggro1025.jeopda.ui.folder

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
