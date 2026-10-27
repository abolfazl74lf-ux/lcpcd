import sys
import re

with open("app/src/test/java/com/example/PhAnalyzerTest.kt", "r") as f:
    content = f.read()

content = re.sub(r'import org\.junit\.runner\.RunWith\nimport org\.robolectric\.RobolectricTestRunner\n?', '', content)

content = content.replace(
    "@RunWith(RobolectricTestRunner::class)\n@RunWith(RobolectricTestRunner::class)",
    "@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)"
)
content = content.replace(
    "@RunWith(RobolectricTestRunner::class)",
    "@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)"
)

# And make sure ALL viewmodel creations are updated
content = re.sub(
    r'PhAnalyzerViewModel\s*\(\s*numRows\s*=\s*4\s*\)',
    "PhAnalyzerViewModel(androidx.test.core.app.ApplicationProvider.getApplicationContext(), numRows = 4)",
    content
)


with open("app/src/test/java/com/example/PhAnalyzerTest.kt", "w") as f:
    f.write(content)

