with open('app/src/main/java/com/example/data/db/AppDatabase.kt', 'r') as f:
    content = f.read()

content = content.replace('version = 8', 'version = 9')

content = content.replace('LuxMeasurementEntity::class]', 'LuxMeasurementEntity::class, VoiceLogEntity::class]')

dao_voice = """
    abstract fun voiceLogDao(): VoiceLogDao
"""
content = content.replace('abstract fun luxMeasurementDao(): LuxMeasurementDao', 'abstract fun luxMeasurementDao(): LuxMeasurementDao' + dao_voice)

with open('app/src/main/java/com/example/data/db/AppDatabase.kt', 'w') as f:
    f.write(content)
