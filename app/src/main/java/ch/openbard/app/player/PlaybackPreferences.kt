package ch.openbard.app.player

import android.content.Context
import androidx.core.content.edit
import androidx.media3.common.Player

/**
 * Stores Media3-owned playback settings that must survive process death.
 *
 * This is a deliberate exception to keeping durable state in Redux. Media3 owns these values at
 * runtime and can change them outside Redux actions, for example from notifications or external
 * controllers. Mirroring them in [ch.openbard.app.redux.AppState] would create two sources of
 * truth that constantly need synchronising.
 *
 * Only Media3 state that cannot live in Redux belongs in this file. Library data, favourites,
 * navigation, permissions and general app settings must not be added here. Extend this class with
 * another typed property when a new Media3-owned setting genuinely needs to survive restarts.
 */
class PlaybackPreferences(
    context: Context,
) {
    private val preferences =
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    var shuffleEnabled: Boolean
        get() = preferences.getBoolean(KEY_SHUFFLE_ENABLED, false)
        set(value) {
            preferences
                .edit {
                    putBoolean(KEY_SHUFFLE_ENABLED, value)
                }
        }

    var repeatMode: Int
        get() =
            preferences
                .getInt(KEY_REPEAT_MODE, Player.REPEAT_MODE_OFF)
                .takeIf(::isValidRepeatMode)
                ?: Player.REPEAT_MODE_OFF
        set(value) {
            val validMode = value.takeIf(::isValidRepeatMode) ?: Player.REPEAT_MODE_OFF
            preferences
                .edit {
                    putInt(KEY_REPEAT_MODE, validMode)
                }
        }

    private fun isValidRepeatMode(mode: Int): Boolean =
        mode == Player.REPEAT_MODE_OFF ||
            mode == Player.REPEAT_MODE_ONE ||
            mode == Player.REPEAT_MODE_ALL

    private companion object {
        const val FILE_NAME = "playback_preferences"
        const val KEY_SHUFFLE_ENABLED = "shuffle_enabled"
        const val KEY_REPEAT_MODE = "repeat_mode"
    }
}
