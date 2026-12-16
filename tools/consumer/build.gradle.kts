plugins { kotlin("multiplatform") version "2.5.0" }
kotlin {
    macosArm64 { binaries.executable() }
    sourceSets.commonMain.dependencies {
        val version = providers.gradleProperty("releaseVersion").get()
        implementation("dev.pyrlyn.macos:sqlite:$version")
        implementation("dev.pyrlyn.macos:lsm:$version")
    }
}
