package com.healthapp.liftiq

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.healthapp.liftiq.ui.LiftIqApp
import com.healthapp.liftiq.ui.viewmodel.LiftIqViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val container = (application as LiftIqApplication).container
        val viewModel = ViewModelProvider(
            owner = this,
            factory = LiftIqViewModel.factory(container)
        )[LiftIqViewModel::class.java]

        setContent {
            LiftIqApp(viewModel = viewModel)
        }
    }
}
