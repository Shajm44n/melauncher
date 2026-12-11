# Keep names readable in crash reports; shrinking still removes unused code.
-dontobfuscate
-keepattributes *Annotation*, InnerClasses, Signature, SourceFile, LineNumberTable

# kotlinx.serialization: the generated serializers are found by reflection.
-keepclassmembers class **$$serializer { *; }
-keepclassmembers @kotlinx.serialization.Serializable class ** { *** Companion; *** $serializer(); kotlinx.serialization.KSerializer serializer(...); }

# Services, receivers and the activity are named in the manifest, so AGP keeps them already.
