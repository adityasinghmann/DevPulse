package io.github.adityasinghmann.devpulse.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** One row per platform: the card shown on the dashboard. Metrics are stored as a JSON array. */
@Entity(tableName = "snapshots", primaryKeys = ["platform"])
data class SnapshotEntity(
    val platform: String,
    val handle: String,
    val headline: String,
    val subtitle: String,
    val metricsJson: String,
    val syncedAtMillis: Long,
)

/**
 * Activity per platform per day. Rows are upserted, never wiped on refresh, so history keeps
 * growing past what an API returns (GitHub's events feed only covers 90 days).
 */
@Entity(tableName = "activity", primaryKeys = ["platform", "epochDay"])
data class ActivityEntity(
    val platform: String,
    val epochDay: Long,
    val count: Int,
)

@Entity(tableName = "rating_points", primaryKeys = ["contestId"])
data class RatingPointEntity(
    val contestId: Int,
    val contestName: String,
    val epochSeconds: Long,
    val rating: Int,
)

/** Projection for the summed-across-platforms heatmap. */
data class DayTotal(val epochDay: Long, val total: Int)

@Dao
interface DevPulseDao {

    @Query("SELECT * FROM snapshots ORDER BY platform")
    fun observeSnapshots(): Flow<List<SnapshotEntity>>

    @Query("SELECT * FROM snapshots WHERE platform = :platform")
    suspend fun snapshot(platform: String): SnapshotEntity?

    @Upsert
    suspend fun upsertSnapshot(snapshot: SnapshotEntity)

    @Query("DELETE FROM snapshots WHERE platform = :platform")
    suspend fun deleteSnapshot(platform: String)

    @Query("SELECT epochDay, SUM(count) AS total FROM activity GROUP BY epochDay")
    fun observeDailyTotals(): Flow<List<DayTotal>>

    @Query("SELECT epochDay, SUM(count) AS total FROM activity GROUP BY epochDay")
    suspend fun dailyTotals(): List<DayTotal>

    @Upsert
    suspend fun upsertActivity(rows: List<ActivityEntity>)

    @Query("DELETE FROM activity WHERE platform = :platform")
    suspend fun clearActivity(platform: String)

    @Query("SELECT * FROM rating_points ORDER BY epochSeconds")
    fun observeRating(): Flow<List<RatingPointEntity>>

    @Upsert
    suspend fun upsertRating(rows: List<RatingPointEntity>)

    @Query("DELETE FROM rating_points")
    suspend fun clearRating()
}

@Database(
    entities = [SnapshotEntity::class, ActivityEntity::class, RatingPointEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class DevPulseDatabase : RoomDatabase() {
    abstract fun dao(): DevPulseDao
}
