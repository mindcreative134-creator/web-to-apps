package com.webtoapp.core.stats

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.webtoapp.data.model.WebApp

/**
 * App
 * ， WebApp 
 */
@Entity(
    tableName = "app_usage_stats",
    indices = [
        Index(value = ["appId"], unique = true),
        Index(value = ["lastUsedAt"]),
        Index(value = ["launchCount"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = WebApp::class,
            parentColumns = ["id"],
            childColumns = ["appId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class AppUsageStats(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val appId: Long,                          //  WebApp ID
    val launchCount: Int = 0,                 // 
    val totalUsageMs: Long = 0,               // （）
    val lastUsedAt: Long = 0,                 // 
    val lastSessionDurationMs: Long = 0,      // （）
    val createdAt: Long = System.currentTimeMillis()
) {
    /**  */
    val formattedTotalUsage: String
        get() {
            val totalSeconds = totalUsageMs / 1000
            val hours = totalSeconds / 3600
            val minutes = (totalSeconds % 3600) / 60
            return when {
                hours > 0 -> "${hours}h ${minutes}m"
                minutes > 0 -> "${minutes}m"
                else -> "<1m"
            }
        }
    
    /** （） */
    val formattedLastUsed: String
        get() {
            if (lastUsedAt == 0L) return ""
            val diff = System.currentTimeMillis() - lastUsedAt
            val minutes = diff / 60_000
            val hours = minutes / 60
            val days = hours / 24
            return when {
                minutes < 1 -> ""
                minutes < 60 -> "${minutes}"
                hours < 24 -> "${hours}"
                days < 30 -> "${days}"
                else -> "${days / 30}"
            }
        }
}
