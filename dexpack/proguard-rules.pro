# Public API that smali hooks call. Names must stay.
-keep public class com.thunder.lock.ThunderLock { public *; }
-keepclassmembers enum com.thunder.lock.** { *; }

# Everything else (including the bundled Kotlin stdlib) is moved into a private
# package so it never clashes with the Kotlin that SystemUI/Settings bundle themselves.
-repackageclasses 'com.thunder.lock.internal.r'
-allowaccessmodification

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-dontwarn kotlin.**
-dontwarn android.os.ServiceManager
-dontwarn com.hchen.**
-dontwarn io.github.proify.**
