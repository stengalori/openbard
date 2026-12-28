package ch.openbard.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import ch.openbard.app.MainActivity
import ch.openbard.app.R
import ch.openbard.app.player.PlaybackService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

internal object WidgetUpdater {
    val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private const val REQUEST_CODE_STRIDE = 4
    private const val REQUEST_CODE_OPEN_APP = 0
    private const val REQUEST_CODE_PREVIOUS = 1
    private const val REQUEST_CODE_TOGGLE = 2
    private const val REQUEST_CODE_NEXT = 3
    private const val ENABLED_ALPHA = 255
    private const val SET_IMAGE_ALPHA = "setImageAlpha"

    @OptIn(UnstableApi::class)
    fun snapshotOf(
        context: Context,
        player: Player,
    ): WidgetSnapshot {
        val mediaItem = if (player.mediaItemCount == 0) null else player.currentMediaItem
        return widgetSnapshotOf(
            title = mediaItem?.mediaMetadata?.title?.toString(),
            artist = mediaItem?.mediaMetadata?.artist?.toString(),
            isPlaying = mediaItem != null && player.isPlaying,
            hasSong = mediaItem != null,
            emptyTitle = context.getString(R.string.widget_nothing_playing),
        )
    }

    fun updateAll(
        context: Context,
        snapshot: WidgetSnapshot,
    ) {
        val manager = AppWidgetManager.getInstance(context)
        update(context, widgetIds(context, manager), snapshot)
    }

    fun update(
        context: Context,
        widgetIds: IntArray,
        snapshot: WidgetSnapshot,
    ) {
        val manager = AppWidgetManager.getInstance(context)
        widgetIds.forEach { widgetId ->
            manager.updateAppWidget(widgetId, remoteViews(context, widgetId, snapshot))
        }
    }

    fun widgetIds(
        context: Context,
        manager: AppWidgetManager,
    ): IntArray = manager.getAppWidgetIds(OpenBardWidgetProvider.componentName(context))

    fun remoteViews(
        context: Context,
        widgetId: Int,
        snapshot: WidgetSnapshot,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_music)
        applyText(views, snapshot)
        views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context, widgetId))
        bindControls(context, views, widgetId, snapshot)
        return views
    }

    private fun applyText(
        views: RemoteViews,
        snapshot: WidgetSnapshot,
    ) {
        views.setTextViewText(R.id.widget_title, snapshot.title)
        views.setTextViewText(R.id.widget_artist, snapshot.artist)
        views.setViewVisibility(
            R.id.widget_artist,
            if (snapshot.hasSong) View.VISIBLE else View.GONE,
        )
    }

    private fun bindControls(
        context: Context,
        views: RemoteViews,
        widgetId: Int,
        snapshot: WidgetSnapshot,
    ) {
        bindControl(
            context = context,
            views = views,
            viewId = R.id.widget_previous,
            widgetId = widgetId,
            command = WidgetCommand.Previous,
            requestCode = REQUEST_CODE_PREVIOUS,
            iconRes = R.drawable.widget_ic_previous,
            enabled = snapshot.hasSong,
        )
        bindControl(
            context = context,
            views = views,
            viewId = R.id.widget_toggle,
            widgetId = widgetId,
            command = WidgetCommand.Toggle,
            requestCode = REQUEST_CODE_TOGGLE,
            iconRes =
                if (snapshot.isPlaying) {
                    R.drawable.widget_ic_pause
                } else {
                    R.drawable.widget_ic_play
                },
            enabled = snapshot.hasSong,
        )
        bindControl(
            context = context,
            views = views,
            viewId = R.id.widget_next,
            widgetId = widgetId,
            command = WidgetCommand.Next,
            requestCode = REQUEST_CODE_NEXT,
            iconRes = R.drawable.widget_ic_next,
            enabled = snapshot.hasSong,
        )
    }

    private fun bindControl(
        context: Context,
        views: RemoteViews,
        viewId: Int,
        widgetId: Int,
        command: WidgetCommand,
        requestCode: Int,
        iconRes: Int,
        enabled: Boolean,
    ) {
        views.setImageViewResource(viewId, iconRes)
        views.setInt(viewId, SET_IMAGE_ALPHA, ENABLED_ALPHA)
        views.setOnClickPendingIntent(
            viewId,
            commandIntent(
                context = context,
                widgetId = widgetId,
                requestCode = requestCode,
                command = if (enabled) command else null,
            ),
        )
    }

    private fun commandIntent(
        context: Context,
        widgetId: Int,
        requestCode: Int,
        command: WidgetCommand?,
    ): PendingIntent {
        val intent =
            Intent(context, PlaybackService::class.java)
                .setAction(PlaybackService.ACTION_WIDGET_COMMAND)
        if (command != null) {
            intent.putExtra(PlaybackService.EXTRA_WIDGET_COMMAND, command.action)
        }
        return PendingIntent.getService(
            context,
            perWidgetRequestCode(widgetId, requestCode),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun openAppIntent(
        context: Context,
        widgetId: Int,
    ): PendingIntent {
        val intent =
            Intent(context, MainActivity::class.java)
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP,
                )
        return PendingIntent.getActivity(
            context,
            perWidgetRequestCode(widgetId, REQUEST_CODE_OPEN_APP),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun perWidgetRequestCode(
        widgetId: Int,
        requestCode: Int,
    ): Int = widgetId * REQUEST_CODE_STRIDE + requestCode
}
