package com.example.alivetasks.reminder

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity

class AlarmReminderActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val forwardIntent = Intent(this, MockCallActivity::class.java).apply {
            putExtras(intent)
            flags = Intent.FLAG_ACTIVITY_FORWARD_RESULT
        }
        startActivity(forwardIntent)
        finish()
    }
}
