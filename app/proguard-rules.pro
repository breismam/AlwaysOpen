# Hardening and Obfuscation Rules
-keep class com.xiuaelectronics.alwaysopen.data.** { *; }
-keepattributes Signature
-keepattributes *Annotation*

# Keep AdMob classes
-keep class com.google.android.gms.ads.** { *; }
-keep class com.google.ads.** { *; }

# General Android protection
-keep public class * extends android.app.Activity
-keep public class * extends android.app.Application
-keep public class * extends android.app.Service
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider

