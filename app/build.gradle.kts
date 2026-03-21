plugins {
    id("com.android.application")
    id("com.google.gms.google-services")
}

android {
    namespace = "com.example.eldra"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.eldra"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
    // ============================================
    // FIREBASE (BOM pour gérer les versions)
    // ============================================
    implementation(platform("com.google.firebase:firebase-bom:34.6.0"))
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-messaging")  // Pour vos notifications
    implementation("com.google.firebase:firebase-storage")    // Pour le projet de votre amie

    // ============================================
    // ANDROIDX CORE & UI
    // ============================================
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation(libs.legacy.support.v4)
    implementation(libs.recyclerview)
    implementation("androidx.cardview:cardview:1.0.0")
    implementation("com.google.android.material:material:1.9.0")

    // ============================================
    // LIFECYCLE (versions explicites)
    // ============================================
    val lifecycleVersion = "2.10.0"
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:$lifecycleVersion")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:$lifecycleVersion")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:$lifecycleVersion")

    // ============================================
    // ROOM DATABASE
    // ============================================
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    annotationProcessor("androidx.room:room-compiler:$roomVersion")

    // ============================================
    // COROUTINES (pour votre projet)
    // ============================================
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.7.3")

    // ============================================
    // WORKMANAGER (pour vos notifications en arrière-plan)
    // ============================================
    implementation("androidx.work:work-runtime:2.9.0")

    // ============================================
    // ANIMATIONS LOTTIE
    // ============================================
    implementation("com.airbnb.android:lottie:6.4.1")  // Version la plus récente

    // ============================================
    // CHARGEMENT D'IMAGES
    // ============================================
    // Glide (utilisé par les deux projets)
    implementation("com.github.bumptech.glide:glide:4.16.0")
    annotationProcessor("com.github.bumptech.glide:compiler:4.16.0")

    // Picasso (utilisé par le projet de votre amie)
    implementation("com.squareup.picasso:picasso:2.8")

    // ============================================
    // ML KIT + CAMERAX (SCAN CODE-BARRES)
    // ============================================
    // ML Kit pour la reconnaissance de code-barres
    implementation("com.google.mlkit:barcode-scanning:17.2.0")

    // CameraX pour l'accès caméra moderne
    implementation("androidx.camera:camera-core:1.3.0")
    implementation("androidx.camera:camera-camera2:1.3.0")
    implementation("androidx.camera:camera-lifecycle:1.3.0")
    implementation("androidx.camera:camera-view:1.3.0")

    // ============================================
    // ZXING (ALTERNATIVE SCAN CODE-BARRES)
    // ============================================
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
    implementation("com.google.zxing:core:3.5.1")

    // ============================================
    // NETWORKING (API CALLS)
    // ============================================
    // Retrofit pour les appels API
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")

    // OkHttp pour les requêtes HTTP
    implementation("com.squareup.okhttp3:okhttp:4.11.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.9.0")

    // ============================================
    // TESTS
    // ============================================
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}