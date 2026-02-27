plugins {
    alias(libs.plugins.android.application)
    id("com.google.gms.google-services")
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.example.primer3"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.primer3"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "2.4"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        getByName("release") {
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

    tasks.register("testClasses")

    kotlinOptions {
        jvmTarget = "11"
    }
}

dependencies {

    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.core.ktx)
    implementation(platform("com.google.firebase:firebase-bom:34.10.0"))
    implementation("com.google.firebase:firebase-analytics:23.0.0")
    implementation("com.google.firebase:firebase-auth:24.0.1")

    implementation("com.google.firebase:firebase-firestore:25.1.2") {
        exclude(group = "com.android.support")
    }

    implementation("com.google.firebase:firebase-database:21.0.0") {
        exclude(group = "com.android.support")
    }

    implementation("com.google.firebase:firebase-storage:21.0.1") {
        exclude(group = "com.android.support")
    }

    implementation("com.squareup.picasso:picasso:2.71828")
    implementation("com.github.bumptech.glide:glide:5.0.5")
    implementation(libs.firebase.messaging)
    implementation(libs.work.runtime)
    annotationProcessor("com.github.bumptech.glide:compiler:5.0.5")
    implementation("com.squareup.okhttp3:okhttp:5.3.2")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("com.airbnb.android:lottie:6.7.1")
    implementation("com.facebook.rebound:rebound:0.3.8")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.recyclerview:recyclerview:1.4.0")
    implementation("androidx.viewpager2:viewpager2:1.1.0")

    implementation("com.prolificinteractive:material-calendarview:1.4.3") {
        exclude(group = "com.android.support")
    }

    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}
