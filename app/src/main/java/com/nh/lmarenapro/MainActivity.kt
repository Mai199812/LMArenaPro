package com.nh.lmarenapro

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nh.lmarenapro.navigation.LMArenaApp
import com.nh.lmarenapro.ui.theme.LMArenaProTheme
import com.nh.lmarenapro.viewmodel.MainViewModel

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val mainViewModel: MainViewModel = viewModel()
            val settings by mainViewModel.settings.collectAsStateWithLifecycle()

            LMArenaProTheme(darkTheme = settings.isDarkTheme) {
                LMArenaApp(viewModel = mainViewModel)
            }
        }
    }
}
