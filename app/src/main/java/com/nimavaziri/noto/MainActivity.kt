package com.nimavaziri.noto

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nimavaziri.noto.online.FlavorOnlineGateway
import com.nimavaziri.noto.ui.NotoApp
import com.nimavaziri.noto.ui.NotoSplashScreen
import com.nimavaziri.noto.ui.NotoViewModel
import com.nimavaziri.noto.ui.theme.NotoTheme

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as NotoApplication
        setContent {
            val vm: NotoViewModel = viewModel(
                factory = NotoViewModel.Factory(
                    app = app,
                    repository = app.repository,
                    preferencesRepository = app.preferencesRepository,
                    onlineGateway = FlavorOnlineGateway
                )
            )
            val prefs by vm.preferences.collectAsStateWithLifecycle()
            LaunchedEffect(prefs.languageTag) {
                val desired = LocaleListCompat.forLanguageTags(prefs.languageTag)
                if (AppCompatDelegate.getApplicationLocales() != desired) {
                    AppCompatDelegate.setApplicationLocales(desired)
                }
            }

            var showSplash by rememberSaveable { mutableStateOf(true) }

            NotoTheme(
                themePreference = prefs.theme,
                isPersian = prefs.languageTag.startsWith("fa")
            ) {
                if (showSplash) {
                    NotoSplashScreen(onFinished = { showSplash = false })
                } else {
                    NotoApp(
                        viewModel = vm,
                        onlineGateway = FlavorOnlineGateway
                    )
                }
            }
        }
    }
}
