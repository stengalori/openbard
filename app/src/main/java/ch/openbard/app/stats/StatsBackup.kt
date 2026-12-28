package ch.openbard.app.stats

import ch.openbard.app.model.ListenRecord
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

const val STATS_BACKUP_VERSION = 1

@Serializable
data class StatsBackup(
    val version: Int = STATS_BACKUP_VERSION,
    val exportedAt: Long,
    val listens: List<ListenRecord>,
)

@Suppress("MagicNumber")
private val backupJson =
    Json {
        prettyPrint = true
        encodeDefaults = true
    }

fun encodeStatsBackup(
    listens: List<ListenRecord>,
    exportedAt: Long = System.currentTimeMillis(),
): String =
    backupJson.encodeToString(
        StatsBackup.serializer(),
        StatsBackup(version = STATS_BACKUP_VERSION, exportedAt = exportedAt, listens = listens),
    )
