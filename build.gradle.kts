
import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import org.jetbrains.intellij.platform.gradle.tasks.GenerateLexerTask
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

// The same as `--stacktrace` param
gradle.startParameter.showStacktrace = ShowStacktrace.ALWAYS

plugins {
    id("java")
    id("org.gradle.idea")
    alias(libs.plugins.kotlin)
    alias(libs.plugins.gradleIntelliJModule)
    alias(libs.plugins.gradleIntelliJPlatform).apply(false) // required to prevent resolution error
    alias(libs.plugins.grammarkit)
    alias(libs.plugins.kover)
}

// When testing, set to `true` if you want to have expected data written (to easily update lexer/parser tests)
val overrideTestData = false

allprojects {
    tasks {
        withType<JavaCompile> {
            sourceCompatibility = JavaVersion.VERSION_25.majorVersion
            targetCompatibility = JavaVersion.VERSION_25.majorVersion
            options.encoding = "UTF-8"
            options.compilerArgs.add("-Xlint:deprecation")
        }

        withType<KotlinCompile> {
            compilerOptions {
                apiVersion.set(KotlinVersion.KOTLIN_2_4)
                languageVersion.set(KotlinVersion.KOTLIN_2_4)
                jvmTarget.set(JvmTarget.JVM_25)
                //allWarningsAsErrors.set(true)
            }
        }

        withType<Test> {
            systemProperty("idea.tests.overwrite.data", overrideTestData)
            systemProperty("java.awt.headless", true) // avoid "Must be precomputed" error, because IDE is not started (LoadingState.APP_STARTED.isOccurred is false)
        }
    }

}

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

tasks.register<Test>("testCompilation") {
    group = "Verification"
    dependsOn(tasks.classes, tasks.testClasses)
    useJUnit {
        include("io/github/intellij/dlanguage/build/**")
    }
}

val generateDocSyntaxLexer = tasks.register<GenerateLexerTask>("generateDocSyntaxLexer") {
    description = "Generate the documentation syntax lexer"
    // source flex file
    sourceFile.set(file("src/main/kotlin/io/github/intellij/dlanguage/features/documentation/DDocLexer.flex"))

    // target directory for lexer
    targetRootOutputDir.set(file("gen/io/github/intellij/dlanguage/features/documentation/"))
}

val generate = tasks.register("generate") {
    description = "Do All code generation"
    outputs.dir("gen")
    dependsOn(generateDocSyntaxLexer)
}


sourceSets {
    main {
        java.srcDirs("src/main/java", "src/main/kotlin", generate, "src/main/jflex")
        // resources.srcDirs("src/main/resources") // specifying the default causes a problem with processResources on Gradle 7
    }
    test {
        java.srcDirs("src/test/java", "src/test/kotlin")
    }
}

tasks.clean {
    delete(generate)
}

dependencies {
    implementation (project(":utils"))
    implementation (project(":debugger"))
    implementation (project(":dlang:psi-impl"))

    testImplementation (project(":dlang:plugin-impl"))

    testImplementation (libs.mockito.kotlin) {
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib")
    }

    testImplementation (libs.junit.engine)
    testRuntimeOnly (libs.junit.engine)

    intellijPlatform {
        intellijIdea(providers.gradleProperty("ideaVersion").get())
        // test on local install Mac:
        //local("/Users/user/Applications/IntelliJ IDEA Ultimate.app")
        bundledModule("intellij.platform.langInjection")

        // TODO remove if when stop support for 2026.2 and merge the two bundledPlugin
        if (providers.gradleProperty("ideaVersion").get().startsWith("2026.2")) {
           bundledModules(
               "intellij.platform.testRunner",
               "intellij.platform.smRunner",
           )
        }
        bundledPlugins(
            "com.intellij.java",
            "com.intellij.java.ide",
            "com.intellij.modules.json",
            "com.intellij.copyright",
            "com.intellij.diagram" // previously "uml"
        )
        // TODO remove if when stop support for 2026.2 and merge the two bundledPlugin
        if (!providers.gradleProperty("ideaVersion").get().startsWith("2026.2")) {
            bundledPlugin(
            "com.intellij.platform.testRunner",
            )
        }

        // not sure if need this:
        // testBundledModule("com.intellij.diagram")

        testFramework(TestFrameworkType.Platform)
        testFramework(TestFrameworkType.Plugin.Java)
    }
}

// Mark the generated sources as generated in intellij idea
idea {
    module {
        generatedSourceDirs = setOf(file("gen"))
    }
}
