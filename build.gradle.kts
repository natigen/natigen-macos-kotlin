import com.vanniktech.maven.publish.MavenPublishBaseExtension
import groovy.json.JsonSlurper
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinNativeCompile

plugins {
    kotlin("multiplatform") version "2.5.0" apply false
    id("com.vanniktech.maven.publish") version "0.37.0" apply false
}
allprojects {
    group = "io.github.pyrlyn.macos"
    version = providers.gradleProperty("releaseVersion").get()
    tasks.withType<KotlinNativeCompile>().configureEach {
        // KLIBs record source paths; keep them relative so a release does not expose the build machine.
        compilerOptions.freeCompilerArgs.add("-Xklib-relative-path-base=${rootProject.projectDir}")
    }
}
val frameworkCatalog = file("tools/frameworks.json")
val catalog = JsonSlurper().parse(frameworkCatalog) as Map<*, *>
val generatedModules = catalog.keys
// The other modules only re-export a few platform.* calls for the sample, so publishing them would add nothing.
// permissions is outside the catalog: Natigen reads a header of this repository there, and it has a hand-written API.
val publishedModules = generatedModules + "permissions"
subprojects {
    if (name in publishedModules) {
        val module = name
        pluginManager.apply("com.vanniktech.maven.publish")
        extensions.configure<MavenPublishBaseExtension> {
            // Uploads wait in the Central Portal until a person presses Publish.
            publishToMavenCentral(automaticRelease = false)
            // Maven Central rejects unsigned files; local checks and GitHub Packages work without a key.
            if (providers.gradleProperty("signingInMemoryKey").isPresent) signAllPublications()
            pom {
                name.set("macOS Kotlin bindings: $module")
                description.set("Kotlin/Native bindings for the macOS SDK, module $module")
                url.set("https://github.com/natigen/natigen-macos-kotlin")
                licenses {
                    license {
                        name.set("Apache-2.0")
                        url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                    }
                }
                developers {
                    developer {
                        id.set("listepo")
                        name.set("Ivan Tugay")
                        url.set("https://github.com/listepo")
                    }
                }
                scm {
                    url.set("https://github.com/natigen/natigen-macos-kotlin")
                    connection.set("scm:git:https://github.com/natigen/natigen-macos-kotlin.git")
                    developerConnection.set("scm:git:ssh://git@github.com/natigen/natigen-macos-kotlin.git")
                }
            }
        }
        extensions.configure<PublishingExtension> {
            repositories {
                // A folder that tools/verify_publication.sh resolves from, never ~/.m2.
                maven(rootProject.layout.buildDirectory.dir("staging")) { name = "Staging" }
                maven("https://maven.pkg.github.com/natigen/natigen-macos-kotlin") {
                    name = "GitHubPackages"
                    credentials {
                        username = providers.environmentVariable("GITHUB_ACTOR").orNull
                        password = providers.environmentVariable("GITHUB_TOKEN").orNull
                    }
                }
            }
        }
    }
    if (name in generatedModules) {
        val module = name
        pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
            val definition = layout.buildDirectory.file("generated/$module.def")
            val natigen = providers.gradleProperty("natigen").orElse("natigen")
            val generateDefinition = tasks.register<Exec>("generateDefinition") {
                workingDir(rootProject.projectDir)
                inputs.files(rootProject.file("tools/generate_framework.py"), frameworkCatalog)
                inputs.property("natigen", natigen)
                outputs.file(definition)
                // Preserve local SDK changes rather than letting Gradle cache a stale definition.
                outputs.upToDateWhen { false }
                commandLine("python3", "tools/generate_framework.py", "--module", module, "--natigen", natigen.get(), "--target", "macos_arm64", "--output", definition.get().asFile.absolutePath)
            }
            // Without any source Kotlin skips the main KLIB, and publishing the module then fails.
            val placeholder = tasks.register("generatePlaceholderSource") {
                val directory = layout.buildDirectory.dir("generated/placeholder")
                outputs.dir(directory)
                doLast { directory.get().file("Package.kt").asFile.writeText("package dev.pyrlyn.macos.$module\n") }
            }
            extensions.configure<KotlinMultiplatformExtension> {
                sourceSets.named { it == "macosArm64Main" }.configureEach {
                    kotlin.srcDir(placeholder)
                    // cinterop reuses the types of these modules instead of declaring them again.
                    dependencies { ((catalog[module] as Map<*, *>)["depends"] as List<*>?)?.forEach { api(project(":$it")) } }
                }
                macosArm64 {
                    compilations.getByName("main") {
                        cinterops.create(module) { definitionFile.set(definition) }
                    }
                }
            }
            tasks.named("cinterop${module.replaceFirstChar { it.uppercase() }}MacosArm64") { dependsOn(generateDefinition) }
        }
    }
}

tasks.register<Exec>("verifyGeneratedLinks") {
    dependsOn(":sample:linkDebugExecutableMacosArm64")
    workingDir(rootProject.projectDir)
    commandLine("python3", "tools/verify_link_matrix.py", "--target", "macos_arm64", "--output", ".build/link-macos_arm64.json")
}
