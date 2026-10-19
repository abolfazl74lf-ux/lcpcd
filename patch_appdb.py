with open('app/src/main/java/com/example/data/db/AppDatabase.kt', 'r') as f:
    content = f.read()

import_timer = """import com.example.ui.calculators.multitimer.TimerEntity
import com.example.ui.calculators.multitimer.TimerDao"""
content = content.replace('import androidx.room.TypeConverters', 'import androidx.room.TypeConverters\n' + import_timer)

content = content.replace('version = 6', 'version = 7')
content = content.replace('entities = [LabNote::class, PhReferenceEntity::class, LabTask::class, ChemicalSafetyInfo::class, WorkflowStage::class]', 'entities = [LabNote::class, PhReferenceEntity::class, LabTask::class, ChemicalSafetyInfo::class, WorkflowStage::class, TimerEntity::class]')

content = content.replace('@TypeConverters(NoteBlockConverters::class, PhReferenceTypeConverters::class, SafetyConverters::class)', '@TypeConverters(NoteBlockConverters::class, PhReferenceTypeConverters::class, SafetyConverters::class, TimerConverters::class)')

dao_timer = """
    abstract fun timerDao(): TimerDao
"""
content = content.replace('abstract fun workflowDao(): WorkflowDao', 'abstract fun workflowDao(): WorkflowDao' + dao_timer)

with open('app/src/main/java/com/example/data/db/AppDatabase.kt', 'w') as f:
    f.write(content)
