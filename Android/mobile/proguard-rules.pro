-renamesourcefileattribute SourceFile
-optimizationpasses 5
# The app has no reflective entry points, so no app classes need keeping.
# Library consumer rules cover kotlinx.serialization, Room and Firebase.
# If reflection is added later, keep what it needs with com.melendez.caelum.**
