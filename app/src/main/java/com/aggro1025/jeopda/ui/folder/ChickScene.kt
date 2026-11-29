package com.aggro1025.jeopda.ui.folder

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.*

@Composable
internal fun ChickScene(modifier: Modifier = Modifier) {
    var tick by remember { mutableLongStateOf(0L) }
    var tapped by remember { mutableLongStateOf(-10000L) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) { lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) { while(true) { delay(50); tick += 50 } } }
    Canvas(modifier.pointerInput(Unit) { detectTapGestures { tapped = tick } }) {
        val w = size.width
        val h = size.height
        val p = min(w / 32f, h / 36f)
        val age = tick - tapped
        val happy = age in 0L..1200L
        val grass = Color(0xFFB5C994)
        val leaf = Color(0xFF78945F)
        val yellow = Color(0xFFFFD66B)
        val shade = Color(0xFFEAB34C)
        val orange = Color(0xFFDB873F)
        val ink = Color(0xFF59422C)
        fun pixel(c: Color, x: Float, y: Float, a: Float = 1f, b: Float = 1f) {
            drawRect(c, Offset(x,y), Size(p*a,p*b))
        }
        for(i in 0..31) {
            val gx = i*w/32f
            val gy = h*.82f + ((i*7)%3)*p*.5f
            drawRect(grass, Offset(gx,gy),Size(w/32f+.5f,h*.91f-gy))
        }
        repeat(7) { i ->
            val x = w*(.06f+i*.145f)
            val y = h*.82f - p*(1+(i%3))
            pixel(leaf,x,y, .45f,2f)
            if(i%2==0) {
                pixel(Color(0xFFFFFAE9),x-p*.7f,y-p,.8f,.8f)
                pixel(Color(0xFFF0A7A1),x,y-p,.8f,.8f)
            }
        }
        val jump = if(happy) abs(sin(age/1200.0*PI*2)).toFloat()*3*p else 0f
        val x = w*.5f-6*p
        val y = h*.82f-12*p-jump
        val sprite = listOf(".....##.....","....##......","...######...","..########..",".##########.",".##########.","############","############","############",".##########.","..########..","...##..##...")
        sprite.forEachIndexed { row,line -> line.forEachIndexed { col,c ->
            if(c=='#') pixel(if(row==11) orange else if(row>=9) shade else yellow,x+col*p,y+row*p)
        } }
        val blink = tick%4200L in 3900L..4199L
        for(ex in listOf(4,8)) pixel(ink,x+ex*p,y+5*p,1f,if(blink) .35f else 1f)
        pixel(orange,x+6*p,y+6*p,2f,1f)
        pixel(Color(0xFFF2A68A),x+3*p,y+7*p,1f,.5f)
        pixel(Color(0xFFF2A68A),x+9*p,y+7*p,1f,.5f)
        val flap = happy && age%240L<120L
        pixel(shade,x-p,y+(if(flap) 5 else 7)*p,2f,2f)
        pixel(shade,x+11*p,y+(if(flap) 5 else 7)*p,2f,2f)
        if(happy) repeat(5) { i ->
            val a = PI*(1.1+i*.2)
            val r = p*(7+age/150f)
            val px = x+6*p+cos(a).toFloat()*r
            val py = y+4*p+sin(a).toFloat()*r
            pixel(orange.copy(alpha=(1-age/1200f).coerceIn(0f,1f)),px,py,.65f,.65f)
        }
    }
}
