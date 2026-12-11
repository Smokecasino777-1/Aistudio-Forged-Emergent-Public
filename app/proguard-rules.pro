# ProGuard optimization and stripping rules for Google Play production release

-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int d(java.lang.String, java.lang.String);
    public static int d(java.lang.String, java.lang.String, java.lang.Throwable);
    public static int v(java.lang.String, java.lang.String);
    public static int v(java.lang.String, java.lang.String, java.lang.Throwable);
}

# Keep annotations, signatures, and data models
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

-keep class com.example.data.** { *; }
-keep class com.example.assistant.** { *; }
-keep class com.example.editor.** { *; }
-keep class com.example.admin.** { *; }
-keep class com.example.sell.** { *; }
-keep class com.example.viewer3d.** { *; }
-keep class app.emergent.fierceforgeios2c75fc60.** { *; }
-keep class com.google.firebase.** { *; }
-keep class com.squareup.moshi.** { *; }
-keepattributes *Parameters*
