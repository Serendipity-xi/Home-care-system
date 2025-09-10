plugins {
    id("com.android.application")
}

android {
    namespace = "com.elderhealth.guardian"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.elderhealth.guardian"
        minSdk = 24
        targetSdk = 33
        versionCode = 1
        versionName = "1.0.0"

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
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    implementation("com.android.volley:volley:1.2.1")
    // CameraX 核心依赖
    implementation("androidx.camera:camera-core:1.3.2")
    implementation("androidx.camera:camera-camera2:1.3.2")
    implementation("androidx.camera:camera-lifecycle:1.3.2")
    implementation("androidx.camera:camera-view:1.3.2")

    // CameraX 视频功能
    implementation("androidx.camera:camera-video:1.3.2")

    // CameraX 扩展功能
    implementation("androidx.camera:camera-extensions:1.3.2")
    // SwipeRefreshLayout依赖
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    // AndroidX核心库
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.11.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")

    // Navigation组件
    implementation("androidx.navigation:navigation-fragment:2.7.6")
    implementation("androidx.navigation:navigation-ui:2.7.6")

    // Lifecycle组件
    implementation("androidx.lifecycle:lifecycle-livedata:2.7.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.7.0")

    // 网络通信库
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // MQTT客户端
    implementation("org.eclipse.paho:org.eclipse.paho.android.service:1.1.1")
    implementation("org.eclipse.paho:org.eclipse.paho.client.mqttv3:1.2.5")

    // JSON 解析库
    implementation("com.google.code.gson:gson:2.10.1")

    // WebSocket
    implementation("org.java-websocket:Java-WebSocket:1.5.4")

    // 图表库
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")

    // 视频播放库 - 替换为新的AndroidX Media3库
    implementation("androidx.media3:media3-exoplayer:1.3.1")  // 核心播放器
    implementation("androidx.media3:media3-ui:1.3.1")         // UI组件

    // 图片加载
    implementation("com.github.bumptech.glide:glide:4.16.0")

    // 权限管理
    implementation("pub.devrel:easypermissions:3.0.0")

    // Room数据库
    implementation("androidx.room:room-runtime:2.6.1")
    implementation(libs.mediarouter)
    annotationProcessor("androidx.room:room-compiler:2.6.1")

    // 测试库
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
}