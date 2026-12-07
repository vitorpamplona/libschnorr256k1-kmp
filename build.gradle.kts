import org.jetbrains.kotlin.gradle.tasks.Kotlin2JsCompile
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask
import org.jetbrains.kotlin.gradle.tasks.KotlinNativeCompile

plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.android.kmp.library) apply false
    alias(libs.plugins.vanniktech.maven.publish) apply false
    alias(libs.plugins.magpie.publish) apply false
}

// JitPack (jitpack.io, jitpack.yml) sets JITPACK=true and VERSION (the tag or commit it builds), and
// serves what lands in ~/.m2 under com.github.vitorpamplona.libschnorr256k1-kmp: the group every
// module's POM and Gradle module metadata name the others by. It has no signing keys.
val jitpack = providers.environmentVariable("JITPACK").orNull == "true"

allprojects {
    group = if (jitpack) "com.github.vitorpamplona.libschnorr256k1-kmp" else "com.vitorpamplona.schnorr256k1"
    version = providers.environmentVariable("VERSION").orNull?.takeIf { jitpack } ?: "1.1.1"
    extra["signPublications"] = !jitpack
}

// Kotlin/Native and Kotlin/JS klibs record the path of every source file. Recording it relative to
// this repository instead of the checkout's absolute path keeps a klib rebuilt in any folder
// byte-identical to the released one.
subprojects {
    val klibPathBase = "-Xklib-relative-path-base=${rootDir.absolutePath}"
    tasks.withType<KotlinNativeCompile>().configureEach { compilerOptions.freeCompilerArgs.add(klibPathBase) }
    tasks.withType<Kotlin2JsCompile>().configureEach { compilerOptions.freeCompilerArgs.add(klibPathBase) }
}

// Compiler warnings are errors on every target and test compilation. On by default, so local, hook
// and CI builds share the same compiler arguments; -PwarningsAsErrors=false turns it off locally.
val warningsAsErrors = providers.gradleProperty("warningsAsErrors").map { it.toBoolean() }.orElse(true)
subprojects {
    tasks.withType<KotlinCompilationTask<*>>().configureEach {
        compilerOptions.allWarningsAsErrors.set(warningsAsErrors)
    }
}

tasks.register<Copy>("installGitHook") {
    from("git-hooks/pre-push")
    into(".git/hooks")
    filePermissions { unix("rwxrwxrwx") }
}
