import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// ---- Supabase المحلي: القيم من gradle property أو متغير بيئة أو local.properties ----
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun supabaseSetting(name: String, default: String = ""): String =
    (project.findProperty(name) as String?)
        ?: System.getenv(name)
        ?: localProperties.getProperty(name)
        ?: default

fun buildConfigString(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "com.example.alumni_connect_ai_redesign"
    compileSdk {
        version = release(37) {
            // GitHub Ubuntu runners publish API 37 as android-37.0.
            // Explicit minorApiLevel keeps AGP's target hash aligned with that SDK directory.
            minorApiLevel = 0
        }
    }

    defaultConfig {
        applicationId = "com.example.alumni_connect_ai_redesign"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "SUPABASE_URL", buildConfigString(supabaseSetting("SUPABASE_URL")))
        buildConfigField("String", "SUPABASE_ANON_KEY", buildConfigString(supabaseSetting("SUPABASE_ANON_KEY")))
    }

    buildTypes {
        debug {
            // الإيمولاتور بيشوف جهاز التطوير على 10.0.2.2. من غير المفتاح التطبيق بيفضل وهمي.
            buildConfigField(
                "String",
                "SUPABASE_URL",
                buildConfigString(supabaseSetting("SUPABASE_URL", "http://10.0.2.2:54321"))
            )
        }
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    testImplementation(libs.junit)
    // اعتمادية اختبار فقط: Dispatchers.setMain عشان ViewModelScope يشتغل على JVM.
    // مفيش أي حاجة منها بتوصل للـAPK.
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
// ---------------------------------------------------------------------------
// ملخص اختبارات الوحدة في الترمينال.
//
// الاختبارات نفسها بتكتب سطر لكل حالة في `build/test-log/unit-cases.txt`
// (`TerminalReport`)، والمهمة دي بتقراه وتطبع إجمالي لكل feature وسطر واحد
// للكل. ليه مش JUnit XML؟ لأن الهدف إن النتيجة تتقرأ من الترمينال مباشرة بعد
// `| tail`، من غير ما تفتح أي ملف.
// ---------------------------------------------------------------------------
val unitCaseLog = layout.buildDirectory.file("test-log/unit-cases.txt")

tasks.register("printUnitSummary") {
    group = "verification"
    description = "يطبع ملخص حالات اختبارات الوحدة (PASS/FAIL لكل feature)"

    dependsOn("testDebugUnitTest")

    val logFileProvider = unitCaseLog

    doLast {
        val logFile = logFileProvider.get().asFile
        if (!logFile.exists()) {
            println("printUnitSummary: مفيش ملف نتائج — الاختبارات ما اشتغلتش.")
            return@doLast
        }

        val totals = linkedMapOf<String, IntArray>()
        var caseCount = 0
        logFile.readLines().forEach { line ->
            val parts = line.split("  ").map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.size < 2) return@forEach
            val status = parts[0]
            if (status != "PASS" && status != "FAIL" && status != "SKIP") return@forEach
            val feature = parts[1]
            val bucket = totals.getOrPut(feature) { IntArray(3) }
            when (status) {
                "PASS" -> bucket[0]++
                "FAIL" -> bucket[1]++
                else -> bucket[2]++
            }
            caseCount++
        }

        println("")
        println("========== ملخص اختبارات الوحدة ==========")
        totals.forEach { (feature, counts) ->
            println(
                "  " + feature.padEnd(30) +
                    "PASS " + counts[0].toString().padStart(3) +
                    "   FAIL " + counts[1].toString().padStart(3) +
                    "   SKIP " + counts[2].toString().padStart(3)
            )
        }
        val passed = totals.values.sumOf { it[0] }
        val failed = totals.values.sumOf { it[1] }
        val skipped = totals.values.sumOf { it[2] }
        println("------------------------------------------")
        println("  الإجمالي: $caseCount حالة — نجح $passed، فشل $failed، اتخطى $skipped")
        println("  السطور الكاملة: ${logFile.path}")
        println("==========================================")
    }
}
