// A separate build on purpose: it sees only the published artifacts, as another project would.
pluginManagement { repositories { gradlePluginPortal(); mavenCentral() } }
dependencyResolutionManagement {
    repositories {
        exclusiveContent {
            forRepository { maven(uri("../../build/staging")) }
            filter { includeGroup("io.github.pyrlyn.macos") }
        }
        mavenCentral()
    }
}
rootProject.name = "consumer"
