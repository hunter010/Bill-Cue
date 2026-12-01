pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        if (providers.gradleProperty("useMavenMirror").orNull == "true") {
            maven("https://maven.aliyun.com/repository/central") {
                content { includeGroup("junit"); includeGroup("org.hamcrest"); includeGroup("com.google.code.findbugs") }
            }
        }
        mavenCentral()
    }
}
rootProject.name = "BillCue"
include(":app")
