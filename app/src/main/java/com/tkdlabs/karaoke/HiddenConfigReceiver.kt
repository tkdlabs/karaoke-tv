package com.tkdlabs.karaoke

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tkdlabs.karaoke.data.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Applies hidden diagnostic/configuration changes sent over adb, e.g.
 * adb shell am broadcast -a com.tkdlabs.karaoke.action.SET_TRANSITION_CONFIG \
 *   -n com.tkdlabs.karaoke/.HiddenConfigReceiver --ez sparks false
 */
class HiddenConfigReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val settings = Settings(context.applicationContext)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val sparks = intent.optionalBoolean("sparks")
                val crossfade = intent.optionalBoolean("crossfade")
                val durationMs = intent.optionalInt("duration_ms")
                val sparkleVariant = intent.getStringExtra("sparkle_variant")
                val chimes = intent.optionalBoolean("chimes")
                if (sparks != null || crossfade != null || durationMs != null ||
                    sparkleVariant != null || chimes != null
                ) {
                    settings.setTransitionConfig(
                        sparks = sparks,
                        crossfade = crossfade,
                        durationMs = durationMs,
                        sparkleVariant = sparkleVariant,
                        chimes = chimes,
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun Intent.optionalBoolean(name: String): Boolean? {
        if (!hasExtra(name)) return null
        val stringValue = getStringExtra(name)
        if (stringValue != null) return stringValue.toBooleanStrictOrNull()
        return getBooleanExtra(name, false)
    }

    private fun Intent.optionalInt(name: String): Int? {
        if (!hasExtra(name)) return null
        val stringValue = getStringExtra(name)
        if (stringValue != null) return stringValue.toIntOrNull()
        return getIntExtra(name, 0)
    }
}
