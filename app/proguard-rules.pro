# Gson
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.cctv.tvplayer.model.** { *; }
-keep class com.google.gson.** { *; }

# Glide
-keep public class * implements com.bumptech.glide.module.GlideModule
-keep class * extends com.bumptech.glide.module.AppGlideModule { <init>(...); }

# Leanback
-keep class androidx.leanback.** { *; }
