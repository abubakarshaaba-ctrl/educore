# Keep Retrofit / Gson models intact for release minification
-keep class ng.educore.app.core.model.** { *; }
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn okhttp3.**
-dontwarn retrofit2.**
