package com.aggro1025.jeopda.session

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.aggro1025.jeopda.MainActivity

/** 스마트폰 모드 알림에서 사용자가 복귀 버튼을 누르면 세션을 종료한다. */
class ReturnToFolderActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SmartSession.end(this)
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }
}
