# Keep HiddenApiBypass and Bluetooth reflection targets
-keep class org.lsposed.hiddenapibypass.** { *; }
-keep class android.bluetooth.** { *; }

# Keep enum names persisted in SharedPreferences
-keepclassmembers enum com.pixelpods.app.protocol.NoiseControlMode {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers enum com.pixelpods.app.protocol.SpatialAudioMode {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers enum com.pixelpods.app.protocol.EqPreset {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers enum com.pixelpods.app.protocol.GestureAction {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers enum com.pixelpods.app.ui.i18n.AppLanguage {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Glance AppWidget
-keep class androidx.glance.** { *; }
-keep class com.pixelpods.app.widget.** { *; }
