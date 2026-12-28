package ch.openbard.app.player

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import ch.openbard.app.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaStoreQuery(
    lastScannedAt: Long,
) {
    private val lastScannedAtSeconds = lastScannedAt / MILLIS_PER_SECOND

    private val projection =
        arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.TRACK,
        )

    private val queryArgs =
        Bundle().apply {
            putString(
                ContentResolver.QUERY_ARG_SQL_SELECTION,
                """
                ${MediaStore.Audio.Media.IS_MUSIC} != 0 AND
                ${MediaStore.Audio.Media.DURATION} >= $MIN_DURATION_MS AND
                (${MediaStore.Audio.Media.DATE_ADDED} > ? OR
                 ${MediaStore.Audio.Media.DATE_MODIFIED} > ?)
                """.trimIndent(),
            )
            putStringArray(
                ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS,
                arrayOf(
                    lastScannedAtSeconds.toString(),
                    lastScannedAtSeconds.toString(),
                ),
            )
            putString(
                ContentResolver.QUERY_ARG_SQL_SORT_ORDER,
                "${MediaStore.Audio.Media.DATE_MODIFIED} DESC",
            )
        }

    private val allIdsQueryArgs =
        Bundle().apply {
            putString(
                ContentResolver.QUERY_ARG_SQL_SELECTION,
                """
                ${MediaStore.Audio.Media.IS_MUSIC} != 0 AND
                ${MediaStore.Audio.Media.DURATION} >= $MIN_DURATION_MS
                """.trimIndent(),
            )
        }

    suspend fun query(context: Context): Map<String, Song>? =
        withContext(Dispatchers.IO) {
            val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            runCatching {
                context.contentResolver
                    .query(collection, projection, queryArgs, null)
                    ?.use { cursor -> readSongs(cursor, collection) }
                    .orEmpty()
            }.onFailure { error ->
                Log.e(TAG, "Error querying music", error)
            }.getOrNull()
        }

    suspend fun queryUrls(context: Context): Set<String>? =
        withContext(Dispatchers.IO) {
            val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            runCatching {
                context.contentResolver
                    .query(
                        collection,
                        arrayOf(MediaStore.Audio.Media._ID),
                        allIdsQueryArgs,
                        null,
                    )?.use { cursor -> readUrls(cursor, collection) }
                    .orEmpty()
            }.onFailure { error ->
                Log.e(TAG, "Error querying music urls", error)
            }.getOrNull()
        }

    private fun readSongs(
        cursor: Cursor,
        collection: Uri,
    ): Map<String, Song> {
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
        val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
        val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
        val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)

        val songs = mutableMapOf<String, Song>()
        while (cursor.moveToNext()) {
            val id = cursor.getLong(idCol)
            val sourceUrl = ContentUris.withAppendedId(collection, id).toString()
            songs[sourceUrl] =
                Song(
                    title = cursor.getString(titleCol).orEmpty(),
                    artist = cursor.getString(artistCol).orEmpty(),
                    album = cursor.getString(albumCol),
                    duration = cursor.getLong(durationCol),
                    sourceUrl = sourceUrl,
                    year = cursor.getInt(yearCol),
                    trackNumber = cursor.getInt(trackCol),
                    albumId = cursor.getLong(albumIdCol),
                )
        }
        return songs
    }

    private fun readUrls(
        cursor: Cursor,
        collection: Uri,
    ): Set<String> {
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val urls = mutableSetOf<String>()
        while (cursor.moveToNext()) {
            urls.add(ContentUris.withAppendedId(collection, cursor.getLong(idCol)).toString())
        }
        return urls
    }

    companion object {
        private const val TAG = "MediaQuery"
        private const val MILLIS_PER_SECOND = 1_000L
        private const val MIN_DURATION_MS = 30_000L

        fun registerObserver(
            context: Context,
            observer: ContentObserver,
        ) {
            context.contentResolver.registerContentObserver(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                true,
                observer,
            )
        }
    }
}
