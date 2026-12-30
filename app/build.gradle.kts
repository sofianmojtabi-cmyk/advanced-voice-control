plugins { id("com.android.application") }

android {
    namespace = "app.sofianxpower.voicecontrol"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.sofianxpower.voicecontrol"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }
    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint { abortOnError = false }
}
