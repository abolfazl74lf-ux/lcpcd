--- app/src/main/java/com/example/ui/safety/emergency/EmergencyFirstAidScreen.kt
+++ app/src/main/java/com/example/ui/safety/emergency/EmergencyFirstAidScreen.kt
@@ -10,13 +10,11 @@
 import androidx.compose.foundation.lazy.items
 import androidx.compose.foundation.shape.CircleShape
 import androidx.compose.foundation.shape.RoundedCornerShape
-import androidx.compose.material.icons.Icons
-import androidx.compose.material.icons.automirrored.filled.ArrowBack
-import androidx.compose.material.icons.filled.Air
-import androidx.compose.material.icons.filled.Bolt
-import androidx.compose.material.icons.filled.Close
-import androidx.compose.material.icons.filled.Healing
-import androidx.compose.material.icons.filled.LocalFireDepartment
-import androidx.compose.material.icons.filled.Pause
-import androidx.compose.material.icons.filled.Phone
-import androidx.compose.material.icons.filled.PlayArrow
-import androidx.compose.material.icons.filled.Refresh
-import androidx.compose.material.icons.filled.Science
-import androidx.compose.material.icons.filled.Search
-import androidx.compose.material.icons.filled.Warning
+import androidx.compose.material.icons.*
+import androidx.compose.material.icons.automirrored.filled.*
+import androidx.compose.material.icons.filled.*
+import androidx.compose.material.icons.outlined.*
 import androidx.compose.material3.*
 import androidx.compose.runtime.*
@@ -69,32 +67,6 @@
                 colors = TopAppBarDefaults.topAppBarColors(
                     containerColor = if (uiState.selectedItem != null) getUrgencyColor(uiState.selectedItem!!.urgency).copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface
                 )
             )
-        },
-        bottomBar = {
-            // Sticky Call 115 Bar
-            Surface(
-                color = Color(0xFFD32F2F),
-                contentColor = Color.White,
-                modifier = Modifier
-                    .fillMaxWidth()
-                    .clickable {
-                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:115"))
-                        context.startActivity(intent)
-                    }
-            ) {
-                Row(
-                    modifier = Modifier
-                        .fillMaxWidth()
-                        .padding(16.dp),
-                    horizontalArrangement = Arrangement.Center,
-                    verticalAlignment = Alignment.CenterVertically
-                ) {
-                    Icon(Icons.Default.Phone, contentDescription = "Call", modifier = Modifier.size(28.dp))
-                    Spacer(modifier = Modifier.width(12.dp))
-                    Text(
-                        "CALL EMERGENCY (115)",
-                        fontWeight = FontWeight.Bold,
-                        style = MaterialTheme.typography.titleLarge
-                    )
-                }
-            }
         }
     ) { paddingValues ->
@@ -148,7 +120,7 @@
         } else {
             LazyVerticalGrid(
                 columns = GridCells.Fixed(2),
-                contentPadding = PaddingValues(16.dp),
+                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
                 horizontalArrangement = Arrangement.spacedBy(12.dp),
                 verticalArrangement = Arrangement.spacedBy(12.dp)
             ) {
@@ -321,11 +293,12 @@
 @Composable
 fun CategoryCard(category: EmergencyCategory, onClick: () -> Unit) {
     val icon = when (category.iconName) {
-        "Science" -> Icons.Default.Science
-        "LocalFireDepartment" -> Icons.Default.LocalFireDepartment
-        "Air" -> Icons.Default.Air
-        "Healing" -> Icons.Default.Healing
-        "Bolt" -> Icons.Default.Bolt
-        "Warning" -> Icons.Default.Warning
-        else -> Icons.Default.Warning
+        "Science" -> Icons.Outlined.Science
+        "LocalFireDepartment" -> Icons.Outlined.LocalFireDepartment
+        "Air" -> Icons.Outlined.Air
+        "Healing" -> Icons.Outlined.Healing
+        "Bolt" -> Icons.Outlined.Bolt
+        "MedicalServices" -> Icons.Outlined.MedicalServices
+        "Warning" -> Icons.Outlined.WarningAmber
+        else -> Icons.Outlined.WarningAmber
     }
 
