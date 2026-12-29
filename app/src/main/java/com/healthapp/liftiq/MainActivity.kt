package com.healthapp.liftiq

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import com.healthapp.liftiq.ui.LiftIqApp
import com.healthapp.liftiq.ui.screens.PrivacyRationaleScreen
import com.healthapp.liftiq.ui.theme.LiftIqTheme
import com.healthapp.liftiq.ui.viewmodel.LiftIqViewModel

class MainActivity : ComponentActivity() {
    private var showPrivacyRationale by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        showPrivacyRationale = savedInstanceState?.getBoolean(KEY_SHOW_PRIVACY_RATIONALE)
            ?: isPrivacyRationaleIntent(intent)

        val container = (application as LiftIqApplication).container
        val viewModel = ViewModelProvider(
            owner = this,
            factory = LiftIqViewModel.factory(container)
        )[LiftIqViewModel::class.java]

        setContent {
            if (showPrivacyRationale) {
                LiftIqTheme {
                    PrivacyRationaleScreen(
                        onClose = {
                            if (isPrivacyRationaleIntent(intent)) {
                                finish()
                            } else {
                                showPrivacyRationale = false
                            }
                        }
                    )
                }
            } else {
                LiftIqApp(
                    viewModel = viewModel,
                    onOpenPrivacyPolicy = { showPrivacyRationale = true }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (isPrivacyRationaleIntent(intent)) {
            showPrivacyRationale = true
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_SHOW_PRIVACY_RATIONALE, showPrivacyRationale)
    }

    private fun isPrivacyRationaleIntent(targetIntent: Intent?): Boolean {
        val action = targetIntent?.action ?: return false
        return action == ACTION_SHOW_PERMISSIONS_RATIONALE ||
            action == ACTION_VIEW_PERMISSION_USAGE
    }

    companion object {
        private const val ACTION_SHOW_PERMISSIONS_RATIONALE =
            "androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE"
        private const val ACTION_VIEW_PERMISSION_USAGE =
            "android.intent.action.VIEW_PERMISSION_USAGE"
        private const val KEY_SHOW_PRIVACY_RATIONALE = "show_privacy_rationale"
    }
}
