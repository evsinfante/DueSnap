# Changes to `app/build.gradle.kts`

Open **`app/build.gradle.kts`** (the one inside the `app` folder, NOT the root one).
Do **not** replace the whole file or the `plugins { }` block. Just add the parts below.

## 1. Inside `android { ... }`

Make sure `minSdk` is 24 (it usually already is), then add `buildFeatures` at the end of the `android { }` block:

```kotlin
android {
    // ... everything Android Studio generated stays ...

    defaultConfig {
        // ...
        minSdk = 24
        // ...
    }

    buildFeatures {
        viewBinding = true
    }
}
```

## 2. Inside `dependencies { ... }`

Keep the lines that are already there and add these at the bottom:

```kotlin
dependencies {
    // ... existing lines (core-ktx, appcompat, material, junit, etc.) stay ...

    // Google ML Kit
    implementation("com.google.mlkit:entity-extraction:16.0.0-beta5")   // finds dates in text
    implementation("com.google.mlkit:text-recognition:16.0.1")          // OCR (bundled, works offline)

    // MVVM + coroutines
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0") // Task.await()

    // Navigation between fragments
    implementation("androidx.navigation:navigation-fragment-ktx:2.8.5")
    implementation("androidx.navigation:navigation-ui-ktx:2.8.5")

    // Lists
    implementation("androidx.recyclerview:recyclerview:1.3.2")

    // Background reminders
    implementation("androidx.work:work-runtime-ktx:2.10.0")
}
```

Then click **Sync Now** in the yellow bar at the top of the editor.

### Notes
- If Android Studio highlights a version and offers a newer one, accepting it is fine.
- If Gradle can't find `entity-extraction:16.0.0-beta5`, check the latest version at
  https://developers.google.com/ml-kit/release-notes and use that.
- No extra Gradle plugins are needed (no kapt/KSP, no safe-args), so this works with
  whatever Kotlin/AGP version your Android Studio created.
