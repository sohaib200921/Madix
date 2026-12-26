import java.util.Properties
import java.util.Random

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.roborazzi)
}

// مفتاح التوقيع من متغيرات البيئة أو من ملف signing.properties خارج المستودع
val signing = Properties().apply {
    val f = rootProject.file("signing.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun secret(name: String): String? = System.getenv(name) ?: signing.getProperty(name)

android {
    namespace = "com.madixnexus.android"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.madixnexus.android"
        minSdk = 26
        targetSdk = 36
        versionCode = 330
        versionName = "3.3.0"
        val server = (project.findProperty("madix.server") as String?) ?: "https://madix.org"
        buildConfigField("String", "SERVER_URL", "\"$server\"")
        // إنشاء الحسابات من الموقع فقط: التطبيق يفتح هذه الصفحة في المتصفح
        val signup = (project.findProperty("madix.signup") as String?) ?: "https://madix.org/signup"
        buildConfigField("String", "SIGNUP_URL", "\"$signup\"")
        // سياسة الخصوصية وشروط الخدمة: روابط تذييل المنتج، تفتح في المتصفح
        val privacy = (project.findProperty("madix.privacy") as String?) ?: "https://madix.org/privacy"
        buildConfigField("String", "PRIVACY_URL", "\"$privacy\"")
        val terms = (project.findProperty("madix.terms") as String?) ?: "https://madix.org/terms"
        buildConfigField("String", "TERMS_URL", "\"$terms\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        val store = secret("MADIX_KEYSTORE")
        if (store != null && file(store).exists()) {
            create("release") {
                storeFile = file(store)
                storePassword = secret("MADIX_KEYSTORE_PASSWORD")
                keyAlias = secret("MADIX_KEY_ALIAS")
                keyPassword = secret("MADIX_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        // نسخة تجربة للهاتف: سرعة النسخة النهائية وحجمها، بمفتاح debug، وتُثبَّت بجانب التطبيق باسم آخر
        create("trial") {
            initWith(getByName("release"))
            applicationIdSuffix = ".trial"
            versionNameSuffix = "-trial"
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "/META-INF/versions/9/previous-compilation-data.bin", "DebugProbesKt.bin")
    }

    // الواجهة عربية دائماً (MainActivity.attachBaseContext)، فلا تُقسَّم الحزمة حسب اللغة
    bundle {
        language { enableSplit = false }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
                // -Pforks=3: أصناف الاختبار على عدة عمليات معاً (كل عملية نحو 2GB)
                it.maxParallelForks = providers.gradleProperty("forks").map(String::toInt).getOrElse(1)
            }
        }
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
        // OldTargetApi: targetSdk 36 مقصود حتى يُجرَّب التطبيق على أندرويد 17 (API 37) ثم يُرفع
        disable += setOf("NewerVersionAvailable", "GradleDependency", "AndroidGradlePluginVersion", "ObsoleteLintCustomCheck", "OldTargetApi")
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
}

androidComponents {
    onVariants { variant -> variant.sources.assets?.addGeneratedSourceDirectory(sealFonts, SealFonts::out) }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.biometric)
    // مفاتيح المرور: من مدير كلمات المرور في الهاتف، وقبل أندرويد 14 عبر خدمات Google Play
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.profileinstaller)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.foundation)
    implementation(libs.compose.animation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.androidx.test.junit)
    // قارئ مستقل للتحقق من أن رموز QR في الكروت تُقرأ
    testImplementation(libs.zxing.core)
}
