--- app/src/main/java/com/example/data/sds/remote/SdsModels.kt
+++ app/src/main/java/com/example/data/sds/remote/SdsModels.kt
@@ -10,5 +10,11 @@
     val source: SdsSource,
     val downloadUrl: String,
     val ghsHazardCodes: List<String>,
-    val signalWord: String?
+    val signalWord: String?,
+    val extendedHazards: List<HazardSection> = emptyList()
+)
+
+data class HazardSection(
+    val title: String,
+    val items: List<String>
 )
