# Keep Retrofit / Gson models intact for release minification
-keep class ng.educore.app.core.model.** { *; }
-keep class ng.educore.app.core.notifications.** { *; }
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn okhttp3.**
-dontwarn retrofit2.**
