# Keep Glance ActionCallback zero-arg constructors
-keepclassmembers class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}

# Keep Room schema / entities
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }

# Keep kotlinx.serialization serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keep,includedescriptorclasses class dev.momentum.daily.**$$serializer { *; }
-keep,includedescriptorclasses class dev.momentum.domain.**$$serializer { *; }
-keepclassmembers class dev.momentum.** {
    *** Companion;
}
