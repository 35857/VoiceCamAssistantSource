# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Keep model classes
-keep class com.voicecam.assistant.** { *; }

# Keep accessibility service
-keep class android.accessibilityservice.** { *; }

# Keep speech recognizer
-keep class android.speech.** { *; }
