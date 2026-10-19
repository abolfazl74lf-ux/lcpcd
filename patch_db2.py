with open("app/src/main/java/com/example/data/db/AppDatabase.kt", "r") as f:
    content = f.read()

content = content.replace("abstract fun sdsDao(): SdsDao", "abstract fun sdsDao(): SdsDao\n    abstract fun mindMapWorkflowDao(): MindMapWorkflowDao")

with open("app/src/main/java/com/example/data/db/AppDatabase.kt", "w") as f:
    f.write(content)
