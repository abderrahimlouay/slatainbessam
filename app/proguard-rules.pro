# --- kotlinx.serialization: keep generated serializers for our @Serializable models ---
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers @kotlinx.serialization.Serializable class com.blueprintdesign.prayerreminder.** {
    *** Companion;
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class com.blueprintdesign.prayerreminder.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.blueprintdesign.prayerreminder.**$$serializer { *; }

# --- Enums persisted by name in settings JSON ---
-keepclassmembers enum com.blueprintdesign.prayerreminder.domain.model.** {
    <fields>;
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# --- adhan (pure Java astronomy) ---
-keep class com.batoulapps.adhan.** { *; }
