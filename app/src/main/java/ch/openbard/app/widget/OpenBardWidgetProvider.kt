package ch.openbard.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import ch.openbard.app.R
import ch.openbard.app.player.PlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

class OpenBardWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        WidgetUpdater.scope.launch {
            try {
                val snapshot = withContext(Dispatchers.Main) { currentSnapshot(appContext) }
                WidgetUpdater.update(appContext, appWidgetIds, snapshot)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun emptySnapshot(context: Context): WidgetSnapshot {
        val emptyTitle = context.getString(R.string.widget_nothing_playing)
        return widgetSnapshotOf(
            title = null,
            artist = null,
            isPlaying = false,
            hasSong = false,
            emptyTitle = emptyTitle,
        )
    }

    companion object {
        internal fun componentName(context: Context): ComponentName {
            val provider = OpenBardWidgetProvider::class.java
            return ComponentName(context, provider)
        }
    }

    @OptIn(UnstableApi::class)
    private suspend fun currentSnapshot(context: Context): WidgetSnapshot {
        val controller =
            suspendCancellableCoroutine { continuation ->
                val future =
                    MediaController
                        .Builder(context, SessionToken(context, PlaybackService.COMPONENT_NAME))
                        .buildAsync()
                future.addListener(
                    { continuation.resume(runCatching { future.get() }.getOrNull()) },
                    Runnable::run,
                )
            }
        return try {
            controller?.let { WidgetUpdater.snapshotOf(context, it) } ?: emptySnapshot(context)
        } finally {
            controller?.release()
        }
    }
}
