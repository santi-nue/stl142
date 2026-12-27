# Keep Rhino internals because scripts may access them dynamically.
-keep class org.mozilla.javascript.** { *; }
-dontwarn org.mozilla.javascript.**

# Keep the JavaScript bridge methods on the custom view.
# Rhino invokes these methods by name at runtime.
-keepclassmembers class com.example.rhinojs.JsCanvasView {
    public *;
}
