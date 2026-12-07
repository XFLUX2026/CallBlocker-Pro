# Keep the background worker name stable for WorkManager jobs persisted across app restarts.
-keep class com.xflux.callblocker.CloudBackupWorker { *; }

# Keep Room database implementation classes and entity metadata.
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
