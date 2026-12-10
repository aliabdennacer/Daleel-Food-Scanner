# Keep kotlinx.serialization metadata
-keepattributes *Annotation*, InnerClasses
-keep,includedescriptorclasses class com.daleel.scanner.**$$serializer { *; }
-keepclassmembers class com.daleel.scanner.** { *** Companion; }
