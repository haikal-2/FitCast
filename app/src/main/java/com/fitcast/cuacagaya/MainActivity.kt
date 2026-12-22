package com.fitcast.cuacagaya

import android.animation.ObjectAnimator
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.fitcast.cuacagaya.ui.auth.AuthViewModel
import com.fitcast.cuacagaya.ui.home.HomeViewModel
import com.fitcast.cuacagaya.ui.navigation.FitCastAppRoot
import com.fitcast.cuacagaya.ui.theme.FitCastTheme
import com.fitcast.cuacagaya.ui.wardrobe.WardrobeViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        val container = (application as FitCastApplication).container

        var isPrefsReady = false
        splashScreen.setKeepOnScreenCondition { !isPrefsReady }
        splashScreen.setOnExitAnimationListener { splashViewProvider ->
            val fadeOut = ObjectAnimator.ofFloat(splashViewProvider.view, View.ALPHA, 1f, 0f).apply {
                duration = 220L
                interpolator = AccelerateDecelerateInterpolator()
                doOnEnd { splashViewProvider.remove() }
            }
            fadeOut.start()
        }

        lifecycleScope.launch {
            try {
                container.userPreferences.preferences.first()
            } finally {
                isPrefsReady = true
            }
        }

        val authViewModel = ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AuthViewModel(
                    container.authGateway,
                    container.wardrobeRepository,
                    container.weatherRepository,
                    container.userPreferences
                ) as T
            }
        })[AuthViewModel::class.java]

        val homeViewModel = ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HomeViewModel(
                    container.weatherRepository,
                    container.wardrobeRepository,
                    container.userPreferences,
                    container.recommendationEngine,
                    container.imageProcessor
                ) as T
            }
        })[HomeViewModel::class.java]

        val wardrobeViewModel = ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return WardrobeViewModel(
                    container.wardrobeRepository,
                    container.userPreferences,
                    container.imageProcessor
                ) as T
            }
        })[WardrobeViewModel::class.java]

        setContent {
            FitCastTheme {
                FitCastAppRoot(
                    authViewModel = authViewModel,
                    homeViewModel = homeViewModel,
                    wardrobeViewModel = wardrobeViewModel,
                    userPreferences = container.userPreferences
                )
            }
        }
    }
}
