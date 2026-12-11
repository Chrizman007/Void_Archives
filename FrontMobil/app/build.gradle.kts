plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.voidarchives"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.voidarchives"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.recyclerview)
    implementation(libs.cardview)

    // Retrofit 2 + Gson Converter + OkHttp
    implementation(libs.retrofit)
    implementation(libs.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.gson)

    // Glide para carga y caché de imágenes
    implementation(libs.glide)
    annotationProcessor(libs.glide.compiler)

    // gRPC sobre HTTP/2 + Protocol Buffers Lite (Consumo RPC Multimedia puerto 50051)
    implementation(libs.grpc.okhttp)
    implementation(libs.grpc.stub)
    implementation(libs.grpc.api)
    implementation(libs.protobuf.javalite)

    testImplementation(libs.junit)
    testImplementation(libs.grpc.okhttp)
    testImplementation(libs.grpc.stub)
    testImplementation(libs.grpc.api)
    testImplementation(libs.protobuf.javalite)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
