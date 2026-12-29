# PaisaTrack ProGuard / R8 Rules

# Keep Room database entities, DAOs, and generated implementations
-keep class com.example.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }

# Keep FileProvider for user-initiated APK updates
-keep class androidx.core.content.FileProvider { *; }
