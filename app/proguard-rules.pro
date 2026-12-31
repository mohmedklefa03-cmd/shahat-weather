# Keep Mihwar models, Compose, MapLibre JNI, WorkManager, and Glance clean in R8 release builds
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations
-keep class ly.mihwar.weather.data.model.** { *; }
-keep class org.maplibre.android.** { *; }
-dontwarn org.maplibre.android.**
-keep class androidx.glance.** { *; }
-keep class ly.mihwar.weather.worker.** { *; }
