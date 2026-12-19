import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("jvm") version "2.5.0"
    kotlin("plugin.compose") version "2.5.0"
    kotlin("plugin.serialization") version "2.5.0"
    id("org.jetbrains.compose") version "1.13.0"
}

group = "com.madixnexus"
version = "1.0.0"

// الخادم والروابط مدمجة في التطبيق كما في تطبيق الأندرويد، وتتغير عند البناء فقط
val server = (findProperty("madix.server") as String?) ?: "https://madix.org"
val signup = (findProperty("madix.signup") as String?) ?: "https://madix.org/signup"
val privacy = (findProperty("madix.privacy") as String?) ?: "https://madix.org/privacy"
val terms = (findProperty("madix.terms") as String?) ?: "https://madix.org/terms"

// الهدف: ويندوز. "-Pmadix.target=host" يبني لنظام الجهاز الحالي للاختبار على لينكس
val target = (findProperty("madix.target") as String?) ?: "host"

val genDir = layout.buildDirectory.dir("generated/buildconfig")
val buildConfig by tasks.registering {
    val out = genDir
    val values = mapOf("VERSION_NAME" to version.toString(), "SERVER_URL" to server, "SIGNUP_URL" to signup, "PRIVACY_URL" to privacy, "TERMS_URL" to terms)
    inputs.property("values", values)
    outputs.dir(out)
    doLast {
        val f = out.get().file("com/madixnexus/desktop/BuildConfig.kt").asFile
        f.parentFile.mkdirs()
        f.writeText(buildString {
            appendLine("package com.madixnexus.desktop")
            appendLine()
            appendLine("object BuildConfig {")
            values.forEach { (k, v) -> appendLine("    const val $k = \"$v\"") }
            appendLine("    const val DEBUG = false")
            appendLine("}")
        })
    }
}

kotlin {
    jvmToolchain(21)
    sourceSets.main { kotlin.srcDir(genDir) }
    compilerOptions {
        freeCompilerArgs.addAll("-Xcontext-parameters")
        optIn.addAll(
            "androidx.compose.foundation.ExperimentalFoundationApi",
            "androidx.compose.foundation.layout.ExperimentalLayoutApi",
            "androidx.compose.material3.ExperimentalMaterial3Api",
            "androidx.compose.ui.ExperimentalComposeUiApi",
            "kotlinx.serialization.ExperimentalSerializationApi",
        )
    }
}
tasks.named("compileKotlin") { dependsOn(buildConfig) }

dependencies {
    when (target) {
        "windows" -> implementation(compose.desktop.windows_x64)
        else -> implementation(compose.desktop.currentOs)
    }
    implementation(compose.foundation)
    implementation(compose.material3)
    implementation(compose.animation)
    implementation(compose.components.resources)
    implementation("org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
    implementation("org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("org.jetbrains.androidx.navigation:navigation-compose:2.10.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
    implementation("com.squareup.okhttp3:okhttp:5.5.1")
    implementation("io.coil-kt.coil3:coil-compose:3.6.3")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.6.3")
    // PDF أصلي للتقارير والكروت والفواتير، والرسم نفسه بـ Skia
    implementation("org.apache.pdfbox:pdfbox:3.0.8")
    // حماية بيانات ويندوز (DPAPI) لرمز الدخول
    implementation("net.java.dev.jna:jna-platform:5.19.1")

    testImplementation(kotlin("test"))
    testImplementation("junit:junit:4.13.2")
    testImplementation(compose.desktop.uiTestJUnit4)
    testImplementation("com.google.zxing:core:3.5.3")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
    testImplementation("com.squareup.okhttp3:mockwebserver3:5.5.1")
}

compose.desktop {
    application {
        mainClass = "com.madixnexus.desktop.MainKt"
        jvmArgs += listOf("-Dfile.encoding=UTF-8", "-Dsun.java2d.d3d=true", "-Xss4m")
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            packageName = "Madix Nexus"
            packageVersion = version.toString()
            vendor = "Madix"
            description = "Madix Nexus"
            modules("java.naming", "java.net.http", "jdk.crypto.ec", "java.sql", "jdk.unsupported", "java.desktop", "java.prefs")
            windows {
                menuGroup = "Madix"
                shortcut = true
                dirChooser = true
                perUserInstall = true
                upgradeUuid = "6f3b8a52-1d0e-4c55-9a7e-5b8f2a0d9c41"
                iconFile.set(project.file("packaging/madix.ico"))
            }
        }
    }
}

tasks.withType<Test> {
    maxHeapSize = "3g"
    systemProperty("java.awt.headless", "true")
}

// مسار مكتبات التشغيل في ملف: لتشغيل التطبيق مباشرة بـ java أثناء التطوير والتجربة
tasks.register("printClasspath") {
    val cp = sourceSets.main.get().runtimeClasspath
    doLast { println(cp.files.joinToString(File.pathSeparator)) }
}
