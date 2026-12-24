package com.myvault.personal.ui

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.navigation.compose.rememberNavController
import com.myvault.personal.MyVaultApp
import com.myvault.personal.ui.navigation.VaultNavHost
import com.myvault.personal.ui.theme.MyVaultTheme

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Immediately dismiss the Android 12+ platform splash screen so it does not appear as a separate pre-unlock screen
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                splashScreenView.remove()
            }
        }

        enableEdgeToEdge()

        // Privacy hardening: Prevent screen capture and recents thumbnails of sensitive documents
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        val securityPreferences = MyVaultApp.instance.securityPreferences

        setContent {
            val themeMode by securityPreferences.themeModeFlow.collectAsState()

            MyVaultTheme(themePreference = themeMode) {
                val navController = rememberNavController()
                VaultNavHost(navController = navController)
            }
        }
    }
}
