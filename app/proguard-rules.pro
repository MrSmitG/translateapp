# Keep crash reporter and overlay service symbols if minify is later enabled.
-keep class com.smitg.translateapp.crash.** { *; }
-keep class com.smitg.translateapp.overlay.** { *; }
