package com.aggro1025.jeopda.ui.settings

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aggro1025.jeopda.session.Bedtime

@Composable
fun BedtimeDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(Bedtime.enabled(context)) }
    var start by remember { mutableIntStateOf(Bedtime.start(context)) }
    var end by remember { mutableIntStateOf(Bedtime.end(context)) }
    var days by remember { mutableIntStateOf(Bedtime.days(context)) }
    fun label(m: Int) = "%02d:%02d".format(m/60,m%60)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("취침 모드") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("자동 전환", Modifier.weight(1f))
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                Text("시작 시간에 폴더폰으로 돌아가요. 이후에도 기존 방법으로 해제할 수 있어요.")
                TextButton(onClick = { TimePickerDialog(context, { _, h, m -> start = h*60+m }, start/60,start%60,true).show() }) { Text("시작  "+label(start)) }
                TextButton(onClick = { TimePickerDialog(context, { _, h, m -> end = h*60+m }, end/60,end%60,true).show() }) { Text("종료  "+label(end)) }
                Text("반복 요일")
                listOf(0..3,4..6).forEach { range ->
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        range.forEach { i ->
                            FilterChip(selected = days and (1 shl i) != 0, onClick = { days = days xor (1 shl i) }, label = { Text(listOf("월","화","수","목","금","토","일")[i]) })
                        }
                    }
                }
                if (start == end || days == 0) Text("서로 다른 시간과 하루 이상의 요일을 선택해 주세요.")
            }
        },
        confirmButton = { TextButton(enabled = start != end && days != 0, onClick = { Bedtime.save(context,enabled,start,end,days); onDismiss() }) { Text("저장") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } }
    )
}
