import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.gradle.api.tasks.compile.JavaCompile

plugins {
    id("com.android.application")
    // AGP 9 内置 Kotlin 支持，无需 org.jetbrains.kotlin.android
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "com.personalvault.vault"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.personalvault.vault"
        minSdk = 26
        targetSdk = 37
        versionCode = 6
        versionName = "0.2.0"

        // 显式声明支持的 ABI，不依赖默认行为：
        // 32 位 ARM（armeabi-v7a）与 64 位 ARM 都要保证带全 ML Kit 条码识别的原生库，
        // x86/x86_64 保留给模拟器调试。
        ndk {
            abiFilters += listOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
        }
    }

    buildTypes {
        release {
            // 阶段3 起开启混淆：类名/方法名重命名是静态防护的第一道，
            // 也是让后续加壳工具能真正处理 DEX 的前提。
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        // 实际字节码目标由下方 ecjwrap 处理（剥 -source/-target）
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources.excludes += "META-INF/AL2.0"
        resources.excludes += "META-INF/LGPL2.1"
        resources.excludes += "META-INF/{AL2.0,LGPL2.1}"
        resources.excludes += "META-INF/INDEX.LIST"
        resources.excludes += "META-INF/io.netty.versions.properties"
    }

    buildFeatures {
        compose = true
    }
}

// AGP 9 内置 Kotlin 会自动把 Kotlin 的 JVM target 与上方 compileOptions 对齐到 17。
// （此工程无需再显式声明 kotlin {} 工具链块；JDK 用运行构建的 JAVA_HOME=JDK17。）

// ---- 沙箱 Java 编译兼容：fork 到 /usr/lib/jvm/java-17-openjdk/bin/ecjwrap ----
// 这台设备的 PRoot 里 JDK21 无法 mprotect 内存；JDK17 的 javac 又不能编 21+ 字节码，
// 所以 Java 编译统一交给 ecjwrap（org.eclipse.jdt 编译器），它剥离 -source/-target/
// --system/-XD 参数并把 android.jar/core-lambda-stubs.jar 换成剔除 java/** 的副本。
tasks.withType<JavaCompile>().configureEach {
    options.isFork = true
    options.forkOptions.executable = "/usr/lib/jvm/java-17-openjdk/bin/ecjwrap"
    options.forkOptions.jvmArgs = listOf("-Xmx3g")
    // ecj 不认识 --release 等参数，清掉，避免 gradle 写入导致报错
    options.release.set(null)
    options.compilerArgs.removeAll { it.startsWith("--release") || it == "-XDstringConcat=indy" }
}

dependencies {
    // Compose BOM
    val composeBom = platform("androidx.compose:compose-bom:2026.09.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.0")

    // COUI (ColorOS 17 皮肤, Compose Multiplatform)
    implementation("io.github.suqi8.coui.kmp:coui-ui:2.1.0")

    // 序列化
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")

    // 相机 + 二维码扫描（Compose 相机库，内置 ML Kit 条码分析，仅支持 aarch64 真机）
    implementation("io.github.ujizin:camposer:1.0.3")
    implementation("io.github.ujizin:camposer-code-scanner:1.0.3")
    implementation("androidx.camera:camera-core:1.5.3")

    debugImplementation("androidx.compose.ui:ui-tooling")
}