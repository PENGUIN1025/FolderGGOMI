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
internal fun GhostScene(modifier: Modifier = Modifier) {
    var tick by remember { mutableLongStateOf(0L) }
    var tapped by remember { mutableLongStateOf(-10000L) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) { lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) { while(true) { delay(50); tick += 50 } } }
    Canvas(modifier.pointerInput(Unit) { detectTapGestures { tapped = tick } }) {
        val w = size.width
        val h = size.height
        val p = min(w / 30f, h / 34f)
        val age = tick - tapped
        val awake = age in 0L..1400L
        val x = w * .5f - 6*p
        val y = h * .65f - 5*p + sin(tick / 650.0).toFloat()*p - if(awake) sin(age / 1400.0 * PI).toFloat()*2*p else 0f
        val ink = Color(0xFFB8ACF0)
        val cream = Color(0xFFFFF6E5)
        val navy = Color(0xFF252542)
        val moon = Offset(w*.79f,h*.43f)
        for(i in 0..6) for(j in 0..6) {
            if((i-3)*(i-3)+(j-3)*(j-3)<=10 && (i-5)*(i-5)+(j-2)*(j-2)>7)
                drawRect(cream, moon+Offset(i*p*.55f,j*p*.55f), Size(p*.55f,p*.55f))
        }
        repeat(15) { i ->
            val sx = w*(.08f + ((i*37)%83)/100f)
            val sy = h*(.39f + ((i*19)%45)/100f)
            val alpha = .35f + .6f*(.5f+.5f*sin(tick/700.0+i).toFloat())
            drawRect(ink.copy(alpha=alpha),Offset(sx,sy),Size(p*.35f,p*.35f))
            if(i%4==0) {
                drawRect(cream.copy(alpha=alpha),Offset(sx-p*.35f,sy),Size(p*1.05f,p*.35f))
                drawRect(cream.copy(alpha=alpha),Offset(sx,sy-p*.35f),Size(p*.35f,p*1.05f))
            }
        }
        val sprite = listOf("....####....","..########..",".##########.",".##########.","############","############","############","############","############",".##########.",".###.###.##.","..#...#...#.")
        sprite.forEachIndexed { row,line -> line.forEachIndexed { col,c ->
            if(c=='#') drawRect(if(row>=9) ink else cream,Offset(x+col*p,y+row*p),Size(p,p))
        } }
        for(ex in listOf(3,8)) {
            drawRect(navy,Offset(x+ex*p,y+4*p),Size(p,if(awake) 2*p else p))
            drawRect(Color(0xFFF0B9C9),Offset(x+(ex-1)*p,y+6*p),Size(p,p*.5f))
        }
        drawRect(navy,Offset(x+5*p,y+6*p),Size(if(awake) 2*p else p,if(awake) 2*p else p*.5f))
        if(awake) repeat(8) { i ->
            val a = i*PI/4
            val r = p*(7+age/140f)
            val center = Offset(x+6*p+cos(a).toFloat()*r,y+5*p+sin(a).toFloat()*r)
            drawRect(cream.copy(alpha=(1-age/1400f).coerceIn(0f,1f)),center,Size(p*.55f,p*.55f))
        }
    }
}
