--- app/src/main/java/com/example/data/sds/local/SdsDownloadManager.kt
+++ app/src/main/java/com/example/data/sds/local/SdsDownloadManager.kt
@@ -10,9 +10,6 @@
 import com.squareup.moshi.Types
 import kotlinx.coroutines.Dispatchers
 import kotlinx.coroutines.withContext
-import okhttp3.OkHttpClient
-import okhttp3.Request
-import java.io.File
-import java.io.FileOutputStream
+import java.io.File
 import java.util.UUID
 
 class SdsDownloadManager(
@@ -20,7 +17,6 @@
     private val sdsDao: SdsDao
 ) {
-    private val okHttpClient = OkHttpClient()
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
 
-            val request = Request.Builder().url(result.downloadUrl).build()
-            
-            okHttpClient.newCall(request).execute().use { response ->
-                if (!response.isSuccessful) {
-                    throw Exception("Failed to download file: ${response.code}")
-                }
-                val body = response.body ?: throw Exception("Empty response body")
-                val contentLength = body.contentLength()
-                val inputStream = body.byteStream()
-                
-                FileOutputStream(file).use { outputStream ->
-                    val buffer = ByteArray(8 * 1024)
-                    var bytesCopied: Long = 0
-                    var bytes = inputStream.read(buffer)
-                    while (bytes >= 0) {
-                        outputStream.write(buffer, 0, bytes)
-                        bytesCopied += bytes
-                        
-                        if (contentLength > 0) {
-                            val progress = (bytesCopied.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f)
-                            onProgress(progress)
-                        }
-                        
-                        bytes = inputStream.read(buffer)
-                    }
-                }
-            }
+            // Generate PDF natively
+            onProgress(0.5f)
+            PdfGenerator.generateSdsPdf(result, file)
+            onProgress(1.0f)
             
             val fileSizeFormatted = formatFileSize(file.length())
