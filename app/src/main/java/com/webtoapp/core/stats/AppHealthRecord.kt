package com.webtoapp.core.stats

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.webtoapp.data.model.WebApp

/**
 * Website
 */
enum class HealthStatus {
    UNKNOWN,    // 
    ONLINE,     // （ < 2s）
    SLOW,       // （ 2-5s）
    OFFLINE     // /
}

/**
 * Website
 */
@Entity(
    tableName = "app_health_records",
    indices = [
        Index(value = ["appId"]),
        Index(value = ["checkedAt"])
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
data class AppHealthRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val appId: Long,
    val url: String,
    val status: HealthStatus = HealthStatus.UNKNOWN,
    val responseTimeMs: Long = 0,             // （）
    val httpStatusCode: Int = 0,              // HTTP 
    val errorMessage: String? = null,
    val checkedAt: Long = System.currentTimeMillis()
)

/**
 * Website（）
 */
data class AppHealthSummary(
    val appId: Long,
    val latestStatus: HealthStatus,
    val latestResponseTimeMs: Long,
    val lastCheckedAt: Long,
    val uptimePercent: Float                  //  24h 
)
