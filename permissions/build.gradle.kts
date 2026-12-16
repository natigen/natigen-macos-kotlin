plugins { kotlin("multiplatform") }

val headerDirectory = layout.projectDirectory.dir("src/nativeInterop/cinterop")
val definition = layout.buildDirectory.file("generated/permissions.def")
val natigen = providers.gradleProperty("natigen").orElse("natigen")
val sdk = providers.exec { commandLine("xcrun", "--sdk", "macosx", "--show-sdk-path") }.standardOutput.asText.map { it.trim() }

val generateDefinition = tasks.register<Exec>("generateDefinition") {
    val output = definition.get().asFile
    inputs.dir(headerDirectory)
    inputs.property("natigen", natigen)
    inputs.property("sdk", sdk)
    outputs.file(output)
    commandLine(
        natigen.get(), headerDirectory.file("natigen_permissions.h").asFile.path, "--language=c", "--target=arm64-apple-macos",
        "--compiler-opt=-isysroot", "--compiler-opt=${sdk.get()}", "--package=dev.pyrlyn.macos.permissions.raw",
        "--linker-opt=-framework", "--linker-opt=ApplicationServices", "-o", output.path,
    )
    // compilerOpts holds only paths of this machine, and cinterop would copy them into the published KLIB.
    doLast { output.writeText(output.readLines().filterNot { it.startsWith("compilerOpts") }.joinToString("\n", postfix = "\n")) }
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
