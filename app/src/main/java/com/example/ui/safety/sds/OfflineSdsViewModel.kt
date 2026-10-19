package com.example.ui.safety.sds

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

data class SdsFile(
    val name: String,
    val file: File,
    val sizeFormatted: String
)

data class SdsUiState(
    val isOnlineSearchMode: Boolean = true,
    val query: String = "",
    val savedFiles: List<SdsFile> = emptyList(),
    val isImporting: Boolean = false
)

class OfflineSdsViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(SdsUiState())
    val uiState: StateFlow<SdsUiState> = _uiState.asStateFlow()

    private val sdsDir = File(application.filesDir, "sds_pdfs")

    init {
        if (!sdsDir.exists()) {
            sdsDir.mkdirs()
        }
        loadSavedFiles()
    }

    fun setOnlineSearchMode(isOnline: Boolean) {
        _uiState.update { it.copy(isOnlineSearchMode = isOnline) }
    }

    fun onQueryChanged(query: String) {
        _uiState.update { it.copy(query = query) }
    }

    fun loadSavedFiles() {
        viewModelScope.launch(Dispatchers.IO) {
            val files = sdsDir.listFiles()?.filter { it.extension.lowercase() == "pdf" }?.map { file ->
                SdsFile(
                    name = file.name,
                    file = file,
                    sizeFormatted = formatFileSize(file.length())
                )
            }?.sortedBy { it.name } ?: emptyList()
            
            _uiState.update { it.copy(savedFiles = files) }
        }
    }

    fun importPdf(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isImporting = true) }
            try {
                val context = getApplication<Application>()
                val contentResolver = context.contentResolver
                
                var originalFileName = "imported_sds_${System.currentTimeMillis()}.pdf"
                contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIndex != -1) {
                            originalFileName = cursor.getString(nameIndex)
                        }
                    }
                }

                // Generate smart filename based on the current search query
                val smartFileName = FileNameUtils.generateSmartFileName(
                    query = _uiState.value.query,
                    fallbackOriginalName = originalFileName,
                    directory = sdsDir
                )

                val destinationFile = File(sdsDir, smartFileName)
                
                contentResolver.openInputStream(uri)?.use { inputStream ->
                    FileOutputStream(destinationFile).use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }
                loadSavedFiles()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _uiState.update { it.copy(isImporting = false) }
            }
        }
    }

    fun renamePdf(oldFile: File, newDisplayName: String): Boolean {
        if (newDisplayName.isBlank()) return false
        val sanitizedName = FileNameUtils.sanitizeRename(newDisplayName)
        val targetFile = File(sdsDir, sanitizedName)
        
        // Return false if collision with another distinct file
        if (targetFile.exists() && targetFile.absolutePath != oldFile.absolutePath) {
            return false
        }
        
        val success = oldFile.renameTo(targetFile)
        if (success) {
            loadSavedFiles()
        }
        return success
    }

    fun deletePdf(file: File) {
        viewModelScope.launch(Dispatchers.IO) {
            if (file.exists()) {
                file.delete()
            }
            loadSavedFiles()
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
