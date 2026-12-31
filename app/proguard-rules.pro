# Keep Mihwar models & Compose essentials clean in minified release builds
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations
-keep class ly.mihwar.weather.data.model.** { *; }
