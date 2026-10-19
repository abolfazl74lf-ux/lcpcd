with open('app/src/main/java/com/example/ui/calculators/multitimer/TimerAlarmReceiver.kt', 'r') as f:
    content = f.read()

content = content.replace('import com.example.ui.MainActivity', 'import com.example.MainActivity')

with open('app/src/main/java/com/example/ui/calculators/multitimer/TimerAlarmReceiver.kt', 'w') as f:
    f.write(content)
