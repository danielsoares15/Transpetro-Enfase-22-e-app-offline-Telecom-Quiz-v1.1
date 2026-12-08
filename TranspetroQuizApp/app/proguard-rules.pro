# Keep app model and TTS classes intact during R8 shrinking
-keep class com.transpetro.telecomquiz.model.** { *; }
-keep public class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}
