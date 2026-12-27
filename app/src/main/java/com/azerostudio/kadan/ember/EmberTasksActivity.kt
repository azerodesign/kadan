package com.azerostudio.kadan.ember

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import com.azerostudio.kadan.KadanApplication
import com.azerostudio.kadan.ui.theme.ThemeMode
import com.facebook.react.ReactHost
import com.facebook.react.interfaces.fabric.ReactSurface

class EmberTasksActivity : ComponentActivity() {
    private var host: ReactHost? = null
    private var surface: ReactSurface? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, true)
        val themeMode = intent.getStringExtra(EXTRA_THEME_MODE)
        val isDark = themeMode == ThemeMode.DARK.name ||
            (themeMode != ThemeMode.LIGHT.name &&
                resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES)
        @Suppress("DEPRECATION")
        val barColor = if (isDark) 0xFF100E0D.toInt() else 0xFFFBF5EF.toInt()
        @Suppress("DEPRECATION")
        window.statusBarColor = barColor
        @Suppress("DEPRECATION")
        window.navigationBarColor = barColor
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }
        try {
            val app = application as KadanApplication
            app.startEmberHost(this)
            val reactHost = app.reactHost
            val props = Bundle().apply {
                putBoolean("reduceMotion", intent.getBooleanExtra(EXTRA_REDUCE_MOTION, false))
                putString("themeMode", intent.getStringExtra(EXTRA_THEME_MODE))
            }
            val reactSurface = reactHost.createSurface(this, "KadanEmberTasks", props)
            host = reactHost
            surface = reactSurface
            setContentView(requireNotNull(reactSurface.view))
            reactSurface.start()
        } catch (failure: Exception) {
            returnToCompose(failure)
        } catch (failure: LinkageError) {
            returnToCompose(failure)
        }
    }

    override fun onResume() {
        super.onResume()
        host?.onHostResume(this) { runOnUiThread(::finish) }
    }

    override fun onPause() {
        host?.onHostPause(this)
        super.onPause()
    }

    override fun onDestroy() {
        surface?.stop()
        host?.onHostDestroy(this)
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        host?.onWindowFocusChange(hasFocus)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        host?.onConfigurationChanged(this)
    }

    internal fun returnToCompose(failure: Throwable) {
        runOnUiThread {
            if (isFinishing || isDestroyed) return@runOnUiThread
            Log.e("KadanEmber", "Ember task surface failed", failure)
            Toast.makeText(this, "Pratinjau Ember belum bisa dibuka.", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    companion object {
        private const val EXTRA_REDUCE_MOTION = "reduce_motion"
        private const val EXTRA_THEME_MODE = "theme_mode"

        internal fun intent(context: Context, reduceMotion: Boolean, themeMode: ThemeMode) =
            Intent(context, EmberTasksActivity::class.java)
                .putExtra(EXTRA_REDUCE_MOTION, reduceMotion)
                .putExtra(EXTRA_THEME_MODE, themeMode.name)
    }
}
