package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ui.shell.WinDeckShellScreen
import com.example.ui.viewmodel.DesktopViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: DesktopViewModel by viewModels()
    private var isDefaultHome by mutableStateOf(false)
    private var hasShortcutHostPermission by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        refreshLauncherPermissions()

        setContent {
            WinDeckShellScreen(
                viewModel = viewModel,
                isDefaultHome = isDefaultHome,
                hasShortcutHostPermission = hasShortcutHostPermission
            )
        }
    }

    override fun onResume() {
        super.onResume()
        refreshLauncherPermissions()
        viewModel.refreshInstalledApps()
        viewModel.refreshRecycleBinCount()
    }

    private fun refreshLauncherPermissions() {
        isDefaultHome = viewModel.appDiscovery.isDefaultHomeLauncher()
        hasShortcutHostPermission = viewModel.appDiscovery.hasShortcutHostPermission()
    }
}
