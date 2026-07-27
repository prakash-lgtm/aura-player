# AuraPlayer application rules.
#
# Keep this file intentionally small. AndroidX, Media3, Room, Hilt, and Coil
# publish their own consumer rules. Add application-specific rules only when a
# verified release build or runtime test demonstrates they are required.

# Preserve useful source information in obfuscated production stack traces.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
