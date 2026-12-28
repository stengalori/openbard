package ch.openbard.app.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class ListenStats(
    val listens: List<ListenRecord> = emptyList(),
)

@Immutable
@Serializable
data class ListenRecord(
    @SerialName("source_url")
    val sourceUrl: String = "",
    val title: String,
    val artist: String,
    val album: String? = null,
    @SerialName("duration_ms")
    val durationMs: Long,
    @SerialName("listened_at")
    val listenedAt: Long,
)
