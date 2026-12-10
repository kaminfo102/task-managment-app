package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import com.example.core.notifications.ReminderNotificationHelper
import com.example.ui.RoozchinApp
import com.example.ui.RoozchinViewModel

class MainActivity : FragmentActivity() {

    private val viewModel: RoozchinViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDeepLink(intent)
        setContent {
            RoozchinApp(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLink(intent)
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppReturnedForeground()
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppEnteredBackground()
    }

    private fun handleDeepLink(intent: Intent?) {
        val taskId = intent?.getStringExtra(ReminderNotificationHelper.EXTRA_TASK_ID)
        if (!taskId.isNullOrBlank()) {
            viewModel.setPendingDeepLinkTask(taskId)
        }
    }
}
