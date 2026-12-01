import com.android.build.api.artifact.SingleArtifact

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}
val buildNumber = providers.gradleProperty("buildNumber").orElse("1")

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

}

// Use public artifact providers; keep AGP's original outputs and metadata intact.
androidComponents {
    onVariants(selector().all()) { variant ->
        val variantTaskName = variant.name.replaceFirstChar { it.uppercaseChar() }
        val output = variant.outputs.first()
        val artifactName = output.versionName.zip(output.versionCode) { version, code ->
            "BillCue-v$version-$code-b${buildNumber.get()}-${variant.name}"
        }
        val destination = layout.buildDirectory.dir("outputs/distributions/${variant.name}")

        val exportApk = tasks.register<Copy>("export${variantTaskName}Apk") {
            group = "build"
            description = "Export the ${variant.name} APK with the Bill Cue filename."
            from(variant.artifacts.get(SingleArtifact.APK)) { include("*.apk") }
            into(destination)
            rename { "${artifactName.get()}.apk" }
        }
        val exportBundle = tasks.register<Copy>("export${variantTaskName}Bundle") {
            group = "build"
            description = "Export the ${variant.name} app bundle with the Bill Cue filename."
            from(variant.artifacts.get(SingleArtifact.BUNDLE))
            into(destination)
            rename { "${artifactName.get()}.aab" }
        }
        tasks.matching { it.name == "assemble$variantTaskName" }.configureEach {
            finalizedBy(exportApk)
        }
        tasks.matching { it.name == "bundle$variantTaskName" }.configureEach {
            finalizedBy(exportBundle)
        }
    }
}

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
