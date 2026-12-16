plugins { kotlin("multiplatform") }
kotlin {
    explicitApi()
    macosArm64()
    sourceSets.macosArm64Test.dependencies { implementation(kotlin("test")) }
}
