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
import ch.openbard.app.redux.Song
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
            MediaStore.Audio.Media.GENRE,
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

    suspend fun query(context: Context): Map<Long, Song>? =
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

    suspend fun queryIds(context: Context): Set<Long>? =
        withContext(Dispatchers.IO) {
            val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            runCatching {
                context.contentResolver
                    .query(
                        collection,
                        arrayOf(MediaStore.Audio.Media._ID),
                        allIdsQueryArgs,
                        null,
                    )?.use { cursor -> readIds(cursor) }
                    .orEmpty()
            }.onFailure { error ->
                Log.e(TAG, "Error querying music ids", error)
            }.getOrNull()
        }

    private fun readSongs(
        cursor: Cursor,
        collection: Uri,
    ): Map<Long, Song> {
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
        val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
        val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
        val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
        val genreCol = cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)

        val songs = mutableMapOf<Long, Song>()
        while (cursor.moveToNext()) {
            val id = cursor.getLong(idCol)
            val albumId = cursor.getLong(albumIdCol)
            songs[id] =
                Song(
                    title = cursor.getString(titleCol).orEmpty(),
                    artist = cursor.getString(artistCol).orEmpty(),
                    album = cursor.getString(albumCol),
                    duration = cursor.getLong(durationCol),
                    sourceUrl = ContentUris.withAppendedId(collection, id).toString(),
                    year = cursor.getInt(yearCol),
                    trackNumber = cursor.getInt(trackCol),
                    genre = genreCol.takeIf { it != -1 }?.let(cursor::getString),
                    artworkUrl = albumArtUri(albumId).toString(),
                )
        }
        return songs
    }

    private fun readIds(cursor: Cursor): Set<Long> {
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val ids = mutableSetOf<Long>()
        while (cursor.moveToNext()) {
            ids.add(cursor.getLong(idCol))
        }
        return ids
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

        private val albumArtBaseUri = MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI

        private fun albumArtUri(id: Long): Uri = ContentUris.withAppendedId(albumArtBaseUri, id)
    }
}
