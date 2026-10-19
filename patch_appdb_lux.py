with open('app/src/main/java/com/example/data/db/AppDatabase.kt', 'r') as f:
    content = f.read()

content = content.replace('version = 7', 'version = 8')

content = content.replace('TimerEntity::class]', 'TimerEntity::class, LuxMeasurementEntity::class]')

dao_lux = """
    abstract fun luxMeasurementDao(): LuxMeasurementDao
"""
content = content.replace('abstract fun timerDao(): TimerDao', 'abstract fun timerDao(): TimerDao' + dao_lux)

with open('app/src/main/java/com/example/data/db/AppDatabase.kt', 'w') as f:
    f.write(content)
