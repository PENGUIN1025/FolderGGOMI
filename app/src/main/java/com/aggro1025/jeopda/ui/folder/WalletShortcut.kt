package com.aggro1025.jeopda.ui.folder

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.mandatorySystemGestures
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aggro1025.jeopda.ui.Lcd

@Composable
internal fun WalletShortcutLayout(available: Boolean, onOpen: () -> Unit, content: @Composable () -> Unit) {
    val showShortcut = available && WindowInsets.ime.getBottom(LocalDensity.current) == 0
    val open by rememberUpdatedState(onOpen)
    // 시스템 홈 제스처가 처리되는 하단 영역 위에서만 월렛 스와이프를 받는다.
    val bottomInsets = WindowInsets.navigationBars.union(WindowInsets.mandatorySystemGestures)
        .only(WindowInsetsSides.Bottom)
    val shortcutInsets = if (showShortcut) Modifier.background(Lcd.body).windowInsetsPadding(bottomInsets) else Modifier
    Column(Modifier.fillMaxSize().then(shortcutInsets)) {
        Box(Modifier.fillMaxWidth().weight(1f)) { content() }
        if (!showShortcut) return@Column
        Box(
            Modifier.fillMaxWidth().height(40.dp)
                .clickable(role = Role.Button, onClick = onOpen)
                .pointerInput(Unit) {
                    var verticalDrag = 0f
                    detectVerticalDragGestures(
                        onDragStart = { verticalDrag = 0f },
                        onDragEnd = { if (verticalDrag <= -24.dp.toPx()) open() },
                        onVerticalDrag = { _, delta -> verticalDrag += delta },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Text("↑ 삼성페이", style = scrText(13.sp, Color.White))
        }
    }
}
