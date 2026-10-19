with open('app/src/main/AndroidManifest.xml', 'r') as f:
    content = f.read()

permissions = """
    <uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" />
    <uses-permission android:name="android.permission.USE_EXACT_ALARM" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <uses-permission android:name="android.permission.VIBRATE" />
    <uses-permission android:name="android.permission.WAKE_LOCK" />
"""
content = content.replace('<uses-permission android:name="android.permission.INTERNET" />', '<uses-permission android:name="android.permission.INTERNET" />' + permissions)

receiver = """
        <receiver android:name=".ui.calculators.multitimer.TimerAlarmReceiver" android:exported="false" />
"""
content = content.replace('</application>', receiver + '\n    </application>')

with open('app/src/main/AndroidManifest.xml', 'w') as f:
    f.write(content)
