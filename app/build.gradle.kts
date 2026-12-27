plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.smartfarm"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.smartfarm"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.viewpager2)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.livedata)
    implementation(libs.google.material)

    // json-server 数据交互：OkHttp3 + Gson
    implementation(libs.okhttp)
    implementation(libs.gson)
}
