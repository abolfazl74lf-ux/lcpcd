import sys
import re

with open("app/src/main/java/com/example/ui/calculators/phstrip/PhAnalyzerViewModel.kt", "r") as f:
    content = f.read()

# Make it AndroidViewModel
content = content.replace("class PhAnalyzerViewModel(", "class PhAnalyzerViewModel(\n    application: android.app.Application,\n")
content = content.replace(": androidx.lifecycle.AndroidViewModel(application) {", ": androidx.lifecycle.AndroidViewModel(application) {")
content = content.replace("import androidx.lifecycle.ViewModel", "import androidx.lifecycle.AndroidViewModel\nimport androidx.lifecycle.viewModelScope\nimport kotlinx.coroutines.launch\nimport kotlinx.coroutines.flow.collectLatest")

# Init block
init_block = """    init {
        viewModelScope.launch {
            val dao = PhCalibrationDatabase.getDatabase(application).phCalibrationDao()
            dao.getAllCalibrationPoints().collectLatest { entities ->
                val converter = PhReferenceTypeConverters()
                val loadedRefs = entities.mapNotNull { entity ->
                    val labArrays = converter.toList(entity.colorsLabJson) ?: return@mapNotNull null
                    val labColors = labArrays.map { LabColor(it[0], it[1], it[2]) }
                    PhReference(entity.phValue, labColors)
                }
                
                if (loadedRefs.isNotEmpty()) {
                    engine.setReferences(loadedRefs)
                    _references.value = engine.references
                    _isCalibrated.value = true
                } else {
                    loadPresetUniversalStripCalibration()
                }
                
                // Pre-load a demo strip for instant interaction
                if (_sampleBitmap.value == null) {
                    loadDemoSample(targetPh = 7.4)
                }
                if (_calibrationBitmap.value == null) {
                    loadDemoCalibrationChart()
                }
            }
        }
    }"""

# replace old init
content = re.sub(r'    init \{.*?\n    \}', init_block, content, flags=re.DOTALL)

# Update addReference to save to DB
add_ref_block = """    fun addReference(ph: Double, rowColors: List<RgbColor>) {
        if (rowColors.size < numRows) {
            _errorMessage.value = "Expected $numRows row colors, but received ${rowColors.size}"
            return
        }
        engine.addReference(ph, rowColors.take(numRows))
        _references.value = engine.references
        _isCalibrated.value = engine.references.isNotEmpty()
        _errorMessage.value = null
        
        // Save to DB
        viewModelScope.launch {
            val dao = PhCalibrationDatabase.getDatabase(getApplication()).phCalibrationDao()
            val refs = engine.references
            val entities = refs.map { ref ->
                val labArrays = ref.rowColors.map { doubleArrayOf(it.l, it.a, it.b) }
                PhReferenceEntity(ref.phValue, PhReferenceTypeConverters().fromList(labArrays) ?: "[]")
            }
            dao.insertCalibration(entities)
        }
    }"""
content = re.sub(r'    fun addReference\(ph: Double, rowColors: List<RgbColor>\) \{.*?(?=    fun deleteReference)', add_ref_block + "\n\n", content, flags=re.DOTALL)


# Update deleteReference to save to DB
del_ref_block = """    fun deleteReference(ph: Double) {
        val current = _references.value.filter { it.phValue != ph }
        engine.setReferences(current)
        _references.value = engine.references
        _isCalibrated.value = engine.references.isNotEmpty()
        
        // Full sync to DB
        viewModelScope.launch {
            val dao = PhCalibrationDatabase.getDatabase(getApplication()).phCalibrationDao()
            dao.deleteAll()
            val refs = engine.references
            if (refs.isNotEmpty()) {
                val entities = refs.map { ref ->
                    val labArrays = ref.rowColors.map { doubleArrayOf(it.l, it.a, it.b) }
                    PhReferenceEntity(ref.phValue, PhReferenceTypeConverters().fromList(labArrays) ?: "[]")
                }
                dao.insertCalibration(entities)
            }
        }
    }"""
content = re.sub(r'    fun deleteReference\(ph: Double\) \{.*?(?=    /\*\*\n     \* Adds a reference)', del_ref_block + "\n\n", content, flags=re.DOTALL)


with open("app/src/main/java/com/example/ui/calculators/phstrip/PhAnalyzerViewModel.kt", "w") as f:
    f.write(content)

print("Updated ViewModel successfully!")
