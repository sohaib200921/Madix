import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.util.Random
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

plugins {
    kotlin("jvm") version "2.5.0"
    kotlin("plugin.compose") version "2.5.0"
    kotlin("plugin.serialization") version "2.5.0"
    id("org.jetbrains.compose") version "1.13.0"
}

group = "com.madixnexus"
version = "2.0.0"

// الخادم والروابط مدمجة في التطبيق كما في تطبيق الأندرويد، وتتغير عند البناء فقط
val server = (findProperty("madix.server") as String?) ?: "https://madix.org"
val signup = (findProperty("madix.signup") as String?) ?: "https://madix.org/signup"
val privacy = (findProperty("madix.privacy") as String?) ?: "https://madix.org/privacy"
val terms = (findProperty("madix.terms") as String?) ?: "https://madix.org/terms"

// الهدف: ويندوز. "-Pmadix.target=host" يبني لنظام الجهاز الحالي للاختبار على لينكس
val target = (findProperty("madix.target") as String?) ?: "host"
val composeVersion = "1.13.0"
val platform = when {
    target == "windows" -> "windows-x64"
    else -> {
        val os = System.getProperty("os.name").lowercase()
        val arm = System.getProperty("os.arch").let { it == "aarch64" || it == "arm64" }
        val name = when {
            os.contains("win") -> "windows"
            os.contains("mac") -> "macos"
            else -> "linux"
        }
        "$name-${if (arm) "arm64" else "x64"}"
    }
}

val genDir = layout.buildDirectory.dir("generated/buildconfig")
val buildConfig = tasks.register("buildConfig") {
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

/**
 * خط ثمانية: رخصته تمنع نشر ملفه، والمستودع عام؛ فملفاته (ThmanyahSerifDisplay-Regular/Medium/Bold.ttf) في مجلد خارجه:
 * -Pmadix.fonts أو MADIX_FONTS، وإلا ~/.fonts/thmanyah. تدخل التطبيق مخلوطة (تُفك في Faces.kt)، وبدونها يُبنى بخط Alexandria.
 */
abstract class SealFonts : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val fonts: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val out: DirectoryProperty

    @TaskAction
    fun seal() {
        val folder = out.get().asFile.resolve("faces")
        folder.deleteRecursively()
        val files = fonts.files.filter { it.isFile }
        if (files.size < 3) {
            logger.warn("Thmanyah font files not found: headings fall back to Alexandria")
            return
        }
        folder.mkdirs()
        files.forEach { f ->
            val bytes = f.readBytes()
            val mask = ByteArray(bytes.size).also { Random(0x4D616469784EL).nextBytes(it) }
            val name = f.nameWithoutExtension.substringAfter('-')
            folder.resolve("$name.bin").writeBytes(ByteArray(bytes.size) { i -> (bytes[i].toInt() xor mask[i].toInt()).toByte() })
        }
    }
}

val sealFonts = tasks.register<SealFonts>("sealFonts") {
    val folder = providers.gradleProperty("madix.fonts").orElse(providers.environmentVariable("MADIX_FONTS"))
        .orElse(providers.systemProperty("user.home").map { "$it/.fonts/thmanyah" })
    fonts.from(listOf("Regular", "Medium", "Bold").map { w -> folder.map { "$it/ThmanyahSerifDisplay-$w.ttf" } })
    out.set(layout.buildDirectory.dir("generated/faces"))
}

kotlin {
    jvmToolchain(21)
    sourceSets.main {
        kotlin.srcDir(genDir)
        resources.srcDir(sealFonts)
    }
    compilerOptions {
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
tasks.named<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>("compileTestKotlin") { compilerOptions.optIn.add("androidx.compose.ui.test.ExperimentalTestApi") }

dependencies {
    implementation("org.jetbrains.compose.desktop:desktop-jvm-$platform:$composeVersion")
    implementation("org.jetbrains.compose.foundation:foundation:$composeVersion")
    implementation("org.jetbrains.compose.material3:material3:1.9.0")
    implementation("org.jetbrains.compose.animation:animation:$composeVersion")
    implementation("org.jetbrains.compose.components:components-resources:$composeVersion")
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
    testImplementation("org.jetbrains.compose.ui:ui-test-junit4:$composeVersion")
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
    // -Pforks=3: أصناف الاختبار على عدة عمليات معاً (كل عملية نحو 2GB)
    maxParallelForks = providers.gradleProperty("forks").map(String::toInt).getOrElse(1)
}

// مسار مكتبات التشغيل في ملف: لتشغيل التطبيق مباشرة بـ java أثناء التطوير والتجربة
tasks.register("printClasspath") {
    val cp = sourceSets.main.get().runtimeClasspath
    doLast { println(cp.files.joinToString(File.pathSeparator)) }
}

// ملفات التطبيق لويندوز (jar + المكتبات) لمثبّت packaging/build-windows.sh؛ يُبنى بـ -Pmadix.target=windows
// اسم كل مكتبة يبدأ بمجموعتها: بعض مكتبات androidx وjetbrains تحمل نفس اسم الملف
tasks.register("windowsApp") {
    val jar = tasks.jar.flatMap { it.archiveFile }
    val artifacts = configurations.runtimeClasspath.get().incoming.artifacts.resolvedArtifacts
    val out = layout.buildDirectory.dir("windows/app")
    inputs.file(jar)
    inputs.files(configurations.runtimeClasspath)
    outputs.dir(out)
    doLast {
        check(target == "windows") { "ابنِ بـ -Pmadix.target=windows" }
        val dir = out.get().asFile
        dir.deleteRecursively()
        dir.mkdirs()
        jar.get().asFile.copyTo(File(dir, "madix-nexus.jar"))
        artifacts.get().forEach { a ->
            val group = (a.id.componentIdentifier as? org.gradle.api.artifacts.component.ModuleComponentIdentifier)?.group
            val name = if (group != null) "$group-${a.file.name}" else a.file.name
            val dest = File(dir, name)
            check(!dest.exists()) { "مكتبة مكررة: $name" }
            if (a.file.name.startsWith("skiko-awt-runtime-all")) windowsOnly(a.file, dest) else a.file.copyTo(dest)
        }
    }
}

// من مكتبة Skia لكل الأنظمة: نبقي ملفات ويندوز x64 فقط (المكتبة وبصمتها وبيانات الخطوط)
fun windowsOnly(src: File, dest: File) {
    var kept = 0
    ZipInputStream(src.inputStream().buffered()).use { zin ->
        ZipOutputStream(dest.outputStream().buffered()).use { zout ->
            while (true) {
                val e = zin.nextEntry ?: break
                val n = e.name
                val other = Regex("linux|macos|arm64").containsMatchIn(n)
                if (!other) {
                    zout.putNextEntry(ZipEntry(n))
                    zin.copyTo(zout)
                    zout.closeEntry()
                    if (n.startsWith("skiko-windows-x64.dll")) kept++
                }
            }
        }
    }
    check(kept == 2) { "مكتبة Skia لويندوز غير موجودة في ${src.name}" }
}
