# Aurora Live – live transcribe + sound labels (Purple / Blue / Magenta)

## Build the APK
1. Install Android Studio (Koala or newer). File → Open → this folder. Let Gradle sync (it creates the Gradle wrapper).
2. Download the YAMNet sound model (with metadata) and save it as
   `app/src/main/assets/yamnet.tflite`
   (TensorFlow Hub: "lite-model/yamnet/classification/tflite/1").
3. Build → Build Bundle(s)/APK(s) → Build APK(s). Output: app/build/outputs/apk/debug/app-debug.apk
4. Install on your phone (allow "install unknown apps"). Needs Android 10+ and Google speech services.

## Notes
- Transcription uses Android's SpeechRecognizer (Google speech); 21 languages in Settings.
- Bluetooth: words are synthesized to a file and played pinned to the Bluetooth device. No Bluetooth = silence, never the speaker.
- Hold button stops transcription, sound detection and Bluetooth speech until pressed again.
- Some phones limit mic sharing between speech recognition and sound detection; if labels stall while talking, test on another device/Android version.
