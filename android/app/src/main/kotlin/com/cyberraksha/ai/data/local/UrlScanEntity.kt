package com.cyberraksha.ai.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "url_scans")
data class UrlScanEntity(
    @PrimaryKey
    val analysisId: String,
    val normalizedDomain: String,
    val sanitizedUrl: String,
    val riskScore: Float,
    val riskClassification: String,
    val isHttps: Boolean,
    val hasIpAddress: Boolean,
    val hasPunycode: Boolean,
    val subdomainCount: Int,
    val brandImpersonation: String? = null,
    val detectionReasons: String, // newline-delimited reasons
    val modelVersion: String,
    val recommendedAction: String,
    val analyzedAt: Long = System.currentTimeMillis()
)

@Dao
interface UrlScanDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScan(scan: UrlScanEntity)

    @Query("SELECT * FROM url_scans ORDER BY analyzedAt DESC LIMIT 100")
    fun getAllScansFlow(): Flow<List<UrlScanEntity>>

    @Query("SELECT COUNT(*) FROM url_scans")
    fun getTotalScansCountFlow(): Flow<Int>

    @Query("DELETE FROM url_scans")
    suspend fun clearAll()
}
