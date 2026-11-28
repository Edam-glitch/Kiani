# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# Preserve persisted model field names across signed APK upgrades.
-keep class com.example.data.model.StudentProfile { *; }
-keep class com.example.data.model.VirtualPet { *; }
-keep class com.example.data.model.LearningTopic { *; }
-keep class com.example.data.model.EvaluationRecord { *; }
-keep class com.example.data.model.CoinTransaction { *; }
-keep class com.example.data.model.InventoryItem { *; }
-keep class com.example.data.model.TutorMessage { *; }
-keep class com.example.data.preferences.LocalProgressSnapshot { *; }
