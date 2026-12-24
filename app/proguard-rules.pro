# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Preserve line numbers and annotations for readable crash stack traces & Room/Compose metadata
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable
-keep class kotlin.Metadata { *; }

# Room Database, DAOs, Entities (keep constructors/fields accessed by Room-generated code)
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Keep enum values/valueOf used in serialization & state persistence
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Android framework & Play Services / ML Kit ship their own consumer ProGuard rules;
# suppress harmless warnings only if org.json stubs are referenced by tests/tools.
-dontwarn org.json.**
