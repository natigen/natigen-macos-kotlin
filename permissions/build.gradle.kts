plugins { kotlin("multiplatform") }

val headerDirectory = layout.projectDirectory.dir("src/nativeInterop/cinterop")
val definition = layout.buildDirectory.file("generated/permissions.def")
val natigen = providers.gradleProperty("natigen").orElse("natigen")

val generateDefinition = tasks.register<Exec>("generateDefinition") {
    workingDir(rootProject.projectDir)
    inputs.property("natigen", natigen)
    outputs.file(definition)
    // The SDK is an input Gradle cannot see, so generate on every build.
    outputs.upToDateWhen { false }
    commandLine("python3", "tools/generate_permissions.py", "--natigen", natigen.get(), "--target", "macos_arm64", "--output", definition.get().asFile.path)
}

kotlin {
    explicitApi()
    macosArm64 {
        compilations.getByName("main") {
            cinterops.create("permissions") {
                definitionFile.set(definition)
                includeDirs(headerDirectory)
            }
        }
    }
    sourceSets.macosArm64Test.dependencies { implementation(kotlin("test")) }
}
tasks.named("cinteropPermissionsMacosArm64") { dependsOn(generateDefinition) }
