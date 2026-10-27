cat << 'INNER_EOF' > app/src/main/java/com/example/data/sds/local/SdsDownloadManager.kt
package com.example.data.sds.local

import android.content.Context
import com.example.data.db.OfflineSdsEntity
import com.example.data.db.SdsDao
import com.example.data.sds.remote.RemoteSdsResult
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class SdsDownloadManager(
    private val context: Context,
    private val sdsDao: SdsDao
) {
    private val moshi = Moshi.Builder().build()
    private val listAdapter = moshi.adapter<List<String>>(Types.newParameterizedType(List::class.java, String::class.java))

    suspend fun downloadAndSaveSds(
        result: RemoteSdsResult,
        onProgress: (Float) -> Unit
    ): Result<OfflineSdsEntity> = withContext(Dispatchers.IO) {
        try {
            val sdsDir = File(context.filesDir, "sds_documents")
            if (!sdsDir.exists()) {
                sdsDir.mkdirs()
            }

            // Create unique filename based on CAS or UUID
            val safeCas = if (result.casNumber.isNotBlank() && result.casNumber != "N/A") {
                result.casNumber.replace(Regex("[^a-zA-Z0-9.-]"), "_")
            } else {
                UUID.randomUUID().toString()
            }
            val fileName = "${safeCas}.pdf"
            val file = File(sdsDir, fileName)

            onProgress(0.5f)
            PdfGenerator.generateSdsPdf(result, file)
            onProgress(1.0f)
            
            val fileSizeFormatted = formatFileSize(file.length())
            val ghsSymbolsJson = listAdapter.toJson(result.ghsHazardCodes)
            
            val entity = OfflineSdsEntity(
                chemicalName = result.chemicalName,
                casNumber = result.casNumber,
                molecularFormula = result.molecularFormula,
                sourceName = result.source.displayName,
                localPdfPath = file.absolutePath,
                fileSizeFormatted = fileSizeFormatted,
                ghsSymbolsJson = ghsSymbolsJson,
                dateAddedTimestamp = System.currentTimeMillis(),
                customTags = result.signalWord ?: ""
            )
            
            val insertedId = sdsDao.insertSds(entity)
            Result.success(entity.copy(id = insertedId))
            
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteSds(sds: OfflineSdsEntity) = withContext(Dispatchers.IO) {
        try {
            val file = File(sds.localPdfPath)
            if (file.exists()) {
                file.delete()
            }
            sdsDao.deleteSds(sds)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun formatFileSize(sizeInBytes: Long): String {
        if (sizeInBytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (Math.log10(sizeInBytes.toDouble()) / Math.log10(1024.0)).toInt()
        return String.format(
            "%.1f %s",
            sizeInBytes / Math.pow(1024.0, digitGroups.toDouble()),
            units[digitGroups]
        )
    }
}
INNER_EOF
