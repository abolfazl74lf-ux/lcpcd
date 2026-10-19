import re

with open('app/src/main/java/com/example/data/db/AppDatabase.kt', 'r') as f:
    content = f.read()

content = re.sub(r'version = \d+', 'version = 10', content)
content = content.replace('VoiceLogEntity::class', 'VoicePairLogEntity::class')
content = content.replace('abstract fun voiceLogDao(): VoiceLogDao', 'abstract fun voicePairLogDao(): VoicePairLogDao')

with open('app/src/main/java/com/example/data/db/AppDatabase.kt', 'w') as f:
    f.write(content)
