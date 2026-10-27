import re

with open("app/src/main/java/com/example/data/db/AppDatabase.kt", "r") as f:
    content = f.read()

# Add new imports
imports = """import com.example.ui.calculators.phstrip.PhReferenceTypeConverters
import com.example.data.db.MindMapWorkflowEntity
import com.example.data.db.MindMapWorkflowDao
import com.example.data.db.WorkflowNodeTypeConverters"""
content = content.replace("import com.example.ui.calculators.phstrip.PhReferenceTypeConverters", imports)

# Update entities and version
old_entities = "@Database(entities = [LabNote::class, PhReferenceEntity::class, LabTask::class, ChemicalSafetyInfo::class, WorkflowStage::class, TimerEntity::class, LuxMeasurementEntity::class, VoicePairLogEntity::class, OfflineSdsEntity::class], version = 11, exportSchema = false)"
new_entities = "@Database(entities = [LabNote::class, PhReferenceEntity::class, LabTask::class, ChemicalSafetyInfo::class, WorkflowStage::class, TimerEntity::class, LuxMeasurementEntity::class, VoicePairLogEntity::class, OfflineSdsEntity::class, MindMapWorkflowEntity::class], version = 12, exportSchema = false)"
content = content.replace(old_entities, new_entities)

# Update type converters
old_converters = "@TypeConverters(NoteBlockConverters::class, PhReferenceTypeConverters::class, SafetyConverters::class, TimerConverters::class)"
new_converters = "@TypeConverters(NoteBlockConverters::class, PhReferenceTypeConverters::class, SafetyConverters::class, TimerConverters::class, WorkflowNodeTypeConverters::class)"
content = content.replace(old_converters, new_converters)

# Add dao method
old_dao = "abstract fun sdsDao(): SdsDao\n}"
new_dao = "abstract fun sdsDao(): SdsDao\n    abstract fun mindMapWorkflowDao(): MindMapWorkflowDao\n}"
content = content.replace(old_dao, new_dao)

with open("app/src/main/java/com/example/data/db/AppDatabase.kt", "w") as f:
    f.write(content)
