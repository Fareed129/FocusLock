package com.focuslock.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.focuslock.app.blocking.AppMonitorService
import com.focuslock.app.ui.MainScreen
import com.focuslock.app.ui.theme.FocusLockTheme

class MainActivity : ComponentActivity() {

    private var mainViewModel: MainViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Ensure foreground protection service starts when app opens.
        AppMonitorService.start(this)

        setContent {
            FocusLockTheme {
                val vm: MainViewModel = viewModel()
                mainViewModel = vm
                MainScreen(viewModel = vm)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        mainViewModel?.refreshAll()
    }
}
