import org.gradle.language.nativeplatform.internal.Dimensions.applicationVariants

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}
android {
    namespace = "com.delivery.bill.cue"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.delivery.bill.cue"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }

    buildFeatures {
        compose = true
    }

    bundle {
        language {
            enableSplit = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    signingConfigs {
        create("release") {
            storeFile = file("bill_cue.jks")
            storePassword = "bill123"
            keyAlias = "bill cue"
            keyPassword = "bill123"
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false

            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    applicationVariants.all {
        var fileName = "Luma Browser"
        fileName += "-v${versionName}"
        fileName += "-${versionCode}"
        fileName += "-b${buildNumber}"
        fileName += "-${buildType.name}"

        outputs.all {
            val output = this as com.android.build.gradle.internal.api.BaseVariantOutputImpl
            val outputFile = output.outputFile
            if (outputFile != null && outputFile.name.endsWith(".apk")) {
                output.outputFileName = "$fileName.apk"
            }
        }

        val taskTargetName = "sign${name.replaceFirstChar { it.uppercaseChar() }}Bundle" // 例如: signReleaseBundle
        tasks.matching { it.name == taskTargetName }.configureEach {
            val finalizeTask = this as com.android.build.gradle.internal.tasks.FinalizeBundleTask
            val finalFile = File(finalizeTask.finalBundleFile.asFile.get().parentFile, "$fileName.aab")
            finalizeTask.finalBundleFile.set(finalFile)
        }
    }
}

val buildNumber = 1

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.07.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.fragment:fragment-ktx:1.8.9")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-savedstate:2.9.2")
    implementation("androidx.room:room-runtime:2.7.2")
    implementation("androidx.room:room-ktx:2.7.2")
    ksp("androidx.room:room-compiler:2.7.2")
    implementation("androidx.work:work-runtime-ktx:2.10.4")
    implementation("androidx.window:window:1.3.0")
}
