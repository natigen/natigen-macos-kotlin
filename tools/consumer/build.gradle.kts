plugins { kotlin("multiplatform") version "2.5.0" }
kotlin {
    macosArm64 { binaries.executable() }
    sourceSets.commonMain.dependencies {
        val version = providers.gradleProperty("releaseVersion").get()
        implementation("io.github.pyrlyn.macos:sqlite:$version")
        implementation("io.github.pyrlyn.macos:lsm:$version")
        implementation("io.github.pyrlyn.macos:permissions:$version")
    }
}
