import com.android.build.api.artifact.SingleArtifact

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}
val buildNumber = providers.gradleProperty("buildNumber").map { value -> value.toInt().also { require(it >= 0) { "buildNumber must be a non-negative integer" } } }.orElse(1)

android {
    namespace = "com.delivery.bill.cue"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.delivery.bill.cue"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "1.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    testBuildType = "qa"
    sourceSets.getByName("androidTest").assets.directories.add(file("schemas").absolutePath)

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
        create("qa") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".qa"
            versionNameSuffix = "-qa"
            matchingFallbacks += listOf("debug")
        }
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

}

androidComponents {
    onVariants(selector().all()) { variant ->
        val title = variant.name.replaceFirstChar { it.uppercaseChar() }
        val output = variant.outputs.first()
        val fileName = output.versionName.zip(output.versionCode) { version, code ->
            "BillCue-v$version-$code-b${buildNumber.get()}-${variant.name}"
        }
        val apk = tasks.register<Copy>("export${title}Apk") {
            description = "apk"
            from(variant.artifacts.get(SingleArtifact.APK)) { include("*.apk") }
            into(layout.buildDirectory.dir("outputs/distributions/${variant.name}/apk"))
            rename { "${fileName.get()}.apk" }
        }
        val bundle = tasks.register<Copy>("export${title}Bundle") {
            description = "aab"
            from(variant.artifacts.get(SingleArtifact.BUNDLE))
            into(layout.buildDirectory.dir("outputs/distributions/${variant.name}/bundle"))
            rename { "${fileName.get()}.aab" }
        }
        tasks.matching { it.name == "assemble$title" }.configureEach { finalizedBy(apk) }
        tasks.matching { it.name == "bundle$title" }.configureEach { finalizedBy(bundle) }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation("com.google.android.gms:play-services-auth:22.0.0")
    implementation("com.android.billingclient:billing:9.1.0")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.07.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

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
