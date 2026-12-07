import org.jetbrains.intellij.platform.gradle.tasks.PrepareSandboxTask
import org.jetbrains.intellij.platform.gradle.tasks.VerifyPluginTask.FailureLevel
import org.jetbrains.intellij.platform.gradle.tasks.VerifyPluginTask.VerificationReportsFormats

fun properties(key: String) = providers.gradleProperty(key).get()

plugins {
    id("org.gradle.idea")
    id("java")
    alias(libs.plugins.gradleIntelliJPlatform)
    alias(libs.plugins.kover)
    alias(libs.plugins.coverallsJacoco)
}

coverallsJacoco {
    reportPath = project.layout.buildDirectory.file("reports/kover/report.xml").get().asFile.absolutePath
    // It is a little bit hacky, but it works. It provides all the sources folders to coverallsJacoco plugin
    // todo: update due to new approach to generated sources
    reportSourceSets += rootProject.allprojects.flatMap {
        listOf(
            it.layout.projectDirectory.file("src/main/java").asFile,
            it.layout.projectDirectory.file("src/main/kotlin").asFile,
            it.layout.projectDirectory.file("build/generated/sources/rdmd-parser/java/main").asFile,
        )
    }
}

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

intellijPlatform {
    buildSearchableOptions = false
    instrumentCode = true
    projectName = "intellij-dlanguage"

    pluginConfiguration {
        version = properties("pluginVersion")
        ideaVersion {
            sinceBuild = properties("pluginSinceBuild")
            untilBuild = properties("pluginUntilBuild")
        }
    }
    publishing {
        token = provider {
            System.getenv("JETBRAINS_TOKEN")
        }
        channels = listOf(properties("publishChannels"))
    }
    pluginVerification {
        ides {
            current()
        }
        // There's no XML format and the HTML output has limited info, so as a workaround out all formats
        // so that we can use the markdown output in CI. As per advice from JetBrains:
        // https://github.com/JetBrains/intellij-platform-gradle-plugin/issues/2255
        // reports will be published to
        // dlang/plugin-impl/build/reports/pluginVerifier/IU-***.***.***/
        verificationReportsFormats = VerificationReportsFormats.ALL

	    // builds now fail on [INTERNAL_API_USAGES, OVERRIDE_ONLY_API_USAGES, SCHEDULED_FOR_REMOVAL_API_USAGES, NOT_DYNAMIC]
        // see: https://platform.jetbrains.com/t/stricter-plugin-verification-in-intellij-platform-gradle-plugin-2-15-0/4169
	    // Ignoring can help when updating the Platform Plugin but errors should be addressed when targeting a new IDE version
        val ignoredFailures = setOf(
            FailureLevel.INTERNAL_API_USAGES,
            FailureLevel.OVERRIDE_ONLY_API_USAGES, // had to ignore for LSP (Serve-D) support
            FailureLevel.SCHEDULED_FOR_REMOVAL_API_USAGES,
            FailureLevel.NOT_DYNAMIC, // no idea where this error comes from
            FailureLevel.PLUGIN_STRUCTURE_WARNINGS, // duplicated 'com.intellij.modules.lang' dependency
//            FailureLevel.MISSING_DEPENDENCIES,
            FailureLevel.COMPATIBILITY_WARNINGS,
            FailureLevel.DEPRECATED_API_USAGES,
            FailureLevel.EXPERIMENTAL_API_USAGES,
        )
        failureLevel = FailureLevel.ALL - ignoredFailures

	    // Or, could just disable all (when working on changes)
        //failureLevel = FailureLevel.NONE
    }
}

tasks {
    runIde {
        jvmArgumentProviders += CommandLineArgumentProvider {
            listOf(
                "-Dide.show.tips.on.startup.default.value=false",
                "-Dide.debug.mode=true",
                // The package names have to be prefixed with a #
                "-Didea.log.debug.categories=#io.github.intellij.dlanguage,#com.intellij.platform.lsp"
                )
        }
    }
    // disable unnecessary plugins in the sandbox IDE when running locally or doing tests
    withType(PrepareSandboxTask::class.java).configureEach {
        disabledPlugins.addAll(
            "com.intellij.ml.llm",
            "com.intellij.mcpServer",
            "com.intellij.findusages.ml",
            "org.jetbrains.completion.full.line",
            "Docker",
            "com.intellij.kubernetes",
            "org.intellij.qodana",
            "org.intellij.groovy",
            "com.jetbrains.codeWithMe",
            "com.intellij.tipsOfTheDay",
            "intellij.jupyter",
            "hg4idea",
            "training"
        )
        // potentially we could disable all bundled plugins using:
//        disabledPlugins.addAll(provider {
//            intellijPlatform.productInfo.bundledPlugins
//        })
    }
}

tasks.register<Test>("testCompilation") {
    description = "Compilation of tests"
    group = "Verification"
    dependsOn(tasks.classes, tasks.testClasses)
    useJUnit {
        include("io/github/intellij/dlanguage/build/**")
    }
}

dependencies {
    intellijPlatform {
        pluginComposedModule(implementation (project(":")))
        pluginComposedModule(implementation (project(":utils")))
        pluginComposedModule(implementation (project(":errorreporting")))
        pluginComposedModule(implementation (project(":debugger")))
        pluginComposedModule(implementation (project(":sdlang")))
        pluginComposedModule(implementation (project(":serve-d")))
        pluginComposedModule(implementation (project(":dub")))
        pluginComposedModule(implementation (project(":dlang:psi-impl")))
        pluginComposedModule(implementation (project(":dlang:idea")))
        pluginComposedModule(implementation (project(":dub:idea")))

        intellijIdea(properties("ideaVersion"))

        bundledModules(
            "intellij.platform.langInjection",
        )
        bundledPlugins(
            "com.intellij.java",
            "com.intellij.java.ide",
            "com.intellij.modules.json",
            "com.intellij.copyright"
        )

        // If not run by CICD, add some useful dev plugins
        if (providers.environmentVariable("CI").orNull == null)
            plugin("psiViewer:${properties("psiViewerVersion")}")

        //plugin("com.intellij.nativeDebug:${properties("nativeDebugVersion")}")
        compatiblePlugin("com.intellij.nativeDebug")

        pluginVerifier()
        zipSigner()
    }

    // theses kover lines are here to generate a merged report of all the projects
    kover (project(":"))
    kover (project(":utils"))
    // don’t include errorreporting as it contains no useful code to cover (not covered by tests)
    // kover (project(":errorreporting"))
    kover (project(":debugger"))
    kover (project(":sdlang"))
    kover (project(":serve-d"))
    kover (project(":dub"))
    kover (project(":dlang:psi-api"))
    kover (project(":dlang:psi-impl"))
}
