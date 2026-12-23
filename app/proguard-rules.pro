# GreenCost release rules. Libraries ship their own consumer rules (Room, Hilt, WorkManager,
# kotlinx.serialization, pdfbox via core:pdf); this file only keeps what reflection needs here.

# Keep line numbers so crash reports from users stay readable.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
