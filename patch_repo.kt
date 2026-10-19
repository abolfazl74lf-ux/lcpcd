--- app/src/main/java/com/example/data/sds/remote/SdsRepository.kt
+++ app/src/main/java/com/example/data/sds/remote/SdsRepository.kt
@@ -37,13 +37,14 @@
         val chemicalName = properties?.iupacName ?: query.replaceFirstChar { it.uppercase() }
         val molecularFormula = properties?.molecularFormula ?: "Unknown"
 
-        // Step 3: Get GHS Data
-        val ghsResponse = dataSource.pubChemApi.getGhsClassification(firstCid)
+        // Step 3: Get Complete Hazard Data
+        val ghsResponse = dataSource.pubChemApi.getGhsClassification(firstCid, "Safety and Hazards")
         
         val ghsHazards = mutableListOf<String>()
         var signalWord: String? = null
         var casNumber = "N/A" // PubChem PUG REST typically doesn't return CAS in the basic prop query, we'll extract it if possible or mock for Phase 1.
+        val extendedSections = mutableListOf<HazardSection>()
 
         ghsResponse.body()?.record?.section?.let { sections ->
-            extractGhsData(sections, ghsHazards) { word ->
+            extractGhsData(sections, ghsHazards, extendedSections) { word ->
                 if (signalWord == null) signalWord = word
             }
         }
@@ -56,7 +57,8 @@
                 source = SdsSource.PUBCHEM,
                 downloadUrl = "https://pubchem.ncbi.nlm.nih.gov/compound/$firstCid#datasheet=LCSS",
                 ghsHazardCodes = ghsHazards.distinct(),
-                signalWord = signalWord
+                signalWord = signalWord,
+                extendedHazards = extendedSections
             )
         )
         return results
@@ -65,30 +67,46 @@
     private fun extractGhsData(
         sections: List<PugViewSection>,
         ghsHazards: MutableList<String>,
+        extendedSections: MutableList<HazardSection>,
         onSignalWordFound: (String) -> Unit
     ) {
         for (section in sections) {
+            val sectionTitle = section.tocHeading ?: ""
+            val sectionItems = mutableListOf<String>()
+            
             section.information?.forEach { info ->
-                if (info.name == "Signal Word") {
+                val infoName = info.name ?: ""
+                
+                if (infoName == "Signal Word") {
                     info.value?.stringWithMarkup?.firstOrNull()?.stringValue?.let {
                         onSignalWordFound(it)
                     }
                 }
-                if (info.name == "GHS Hazard Statements") {
+                
+                if (infoName == "GHS Hazard Statements") {
                     info.value?.stringWithMarkup?.forEach { strMarkup ->
                         strMarkup.stringValue?.let { stmt ->
-                            // Look for H-codes like "H225", "H319"
                             val regex = Regex("H\\d{3}[a-zA-Z]*")
                             val match = regex.find(stmt)
                             if (match != null) {
-                                // Add the whole statement or just the code? The request said "e.g., H225, H319", so let's extract the code.
-                                // Actually, let's include the short code, or the full line. Let's include the whole line so it's readable in UI.
                                 ghsHazards.add(stmt.substringBefore(" [").trim())
                             }
                         }
                     }
+                } else if (infoName.isNotBlank() && infoName != "Signal Word" && infoName != "Hazard Classes and Categories") {
+                    info.value?.stringWithMarkup?.forEach { strMarkup ->
+                        strMarkup.stringValue?.let { stmt ->
+                            sectionItems.add("$infoName: $stmt")
+                        }
+                    }
+                } else if (infoName.isBlank()) {
+                    info.value?.stringWithMarkup?.forEach { strMarkup ->
+                        strMarkup.stringValue?.let { stmt ->
+                            sectionItems.add(stmt)
+                        }
+                    }
                 }
             }
             
+            if (sectionItems.isNotEmpty() && sectionTitle != "GHS Classification" && sectionTitle != "Safety and Hazards" && sectionTitle != "Hazards Identification") {
+                extendedSections.add(HazardSection(sectionTitle, sectionItems.distinct()))
+            }
+            
             section.subSections?.let { sub ->
-                extractGhsData(sub, ghsHazards, onSignalWordFound)
+                extractGhsData(sub, ghsHazards, extendedSections, onSignalWordFound)
             }
         }
     }
