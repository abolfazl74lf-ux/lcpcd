import sys
import re

with open("app/src/main/java/com/example/ui/calculators/phstrip/PhStripRoiOverlay.kt", "r") as f:
    content = f.read()

content = content.replace(
    "roiCenters: androidx.compose.runtime.snapshots.SnapshotStateList<Offset>,",
    "roiCenters: androidx.compose.runtime.snapshots.SnapshotStateList<Offset>,\n    selectedRoiSize: Int = 100,"
)

# Regex to find drawing size
content = re.sub(
    r"val roiHalfBmp = \(minOf\(bmpWidth, bmpHeight\) / 14f\)\.coerceAtLeast\(16f\)\s+val boxWidthScreen = roiHalfBmp \* 2f \* scale\s+val boxHeightScreen = roiHalfBmp \* 2f \* scale",
    "val boxWidthScreen = selectedRoiSize.toFloat()\n            val boxHeightScreen = selectedRoiSize.toFloat()\n            val roiHalfBmp = (selectedRoiSize / 2f) / scale",
    content
)

with open("app/src/main/java/com/example/ui/calculators/phstrip/PhStripRoiOverlay.kt", "w") as f:
    f.write(content)
