package com.example.alivetasks.widget

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/** Routes collection clicks without bringing the app forward for checkbox actions. */
class TaskWidgetClickActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.data?.authority == "widget-item") {
            if (intent.action == TaskWidgetReceiver.ACTION_SET_HABIT_CHECK_IN) {
                sendBroadcast(Intent(this, TaskWidgetReceiver::class.java).apply {
                    action = TaskWidgetReceiver.ACTION_SET_HABIT_CHECK_IN
                    putExtras(intent)
                })
            } else {
                startActivity(HomeScreenShortcuts.widgetIntent(this, HomeScreenShortcuts.ACTION_OPEN_ITEM).apply {
                    putExtras(intent)
                })
            }
            finish()
            return
        }
        val taskId = intent.data?.takeIf { it.scheme == "alivetasks" && it.authority == "widget-task" }?.lastPathSegment
        if (!taskId.isNullOrBlank()) {
            if (intent.hasExtra(TaskWidgetReceiver.EXTRA_IS_DONE)) {
                sendBroadcast(Intent(this, TaskWidgetReceiver::class.java).apply {
                    action = TaskWidgetReceiver.ACTION_TOGGLE_TASK_STATUS
                    putExtra(TaskWidgetReceiver.EXTRA_TASK_ID, taskId)
                    putExtra(TaskWidgetReceiver.EXTRA_IS_DONE, intent.getBooleanExtra(TaskWidgetReceiver.EXTRA_IS_DONE, false))
                })
            } else {
                startActivity(HomeScreenShortcuts.widgetIntent(this, HomeScreenShortcuts.ACTION_OPEN_ITEM).apply {
                    putExtra(HomeScreenShortcuts.EXTRA_ITEM_TYPE, HomeScreenShortcuts.Capture.TASK.name)
                    putExtra(HomeScreenShortcuts.EXTRA_ITEM_ID, taskId)
                })
            }
        }
        finish()
    }
}
