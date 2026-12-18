# ML Kit, CameraX, Compose, and Haze ship consumer ProGuard rules.
# kotlinx-serialization is used only through the JsonElement tree API (no @Serializable classes).
# Add rules here only if a release build or phone test shows a specific issue, with a comment explaining why.

# R8 full mode strips default constructors unless explicitly kept.
# firebase-components ships `-keep class * implements ComponentRegistrar` without `{ <init>(); }`,
# so ML Kit registrars fail reflective instantiation (NoSuchMethodException) and ObjectDetection.getClient() crashes with NPE.
-keep class * implements com.google.firebase.components.ComponentRegistrar {
    <init>();
}
