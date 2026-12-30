import net.ltgt.gradle.errorprone.errorprone
import org.gradle.process.CommandLineArgumentProvider

plugins {
    id("umath.library-conventions")
    alias(libs.plugins.jmh)
}

description = "Zero-dependency unsigned integer types and low-level arithmetic for modern Java."

val moduleName = "dev.gateguardian.umath"
val baseClasses = tasks.compileJava.flatMap { it.destinationDirectory }

// @NullMarked references ElementType.MODULE. Compile only package metadata against the build JDK.
val compilePackageInfo = tasks.register<JavaCompile>("compilePackageInfo") {
    source(fileTree("src/main/java") { include("**/package-info.java") })
    classpath = configurations.compileClasspath.get()
    destinationDirectory.set(layout.buildDirectory.dir("classes/java/mainPackageInfo"))
    sourceCompatibility = "8"
    targetCompatibility = "8"
}

sourceSets.main.get().output.dir(compilePackageInfo.flatMap { it.destinationDirectory })

tasks.compileJava {
    exclude("**/package-info.java")
    options.release.set(8)
}

private class PatchModuleArgs(
    private val moduleName: String,
    @get:Classpath val classes: Provider<Directory>,
) : CommandLineArgumentProvider {
    override fun asArguments() = listOf("--patch-module", "$moduleName=${classes.get().asFile}")
}

val releases = listOf(9, 18).associateWith { version ->
    val sources = sourceSets.create("java$version") {
        java.srcDir("src/main/java$version")
    }
    tasks.named<JavaCompile>(sources.compileJavaTaskName) {
        options.release.set(version)
    }
    sources
}

configurations["java9CompileOnly"].extendsFrom(configurations.compileOnly.get())
tasks.named<JavaCompile>(releases.getValue(9).compileJavaTaskName) {
    options.compilerArgumentProviders.add(PatchModuleArgs(moduleName, baseClasses))
}

val coreJar = tasks.named<Jar>("jar") {
    // IntelliJ imports main separately from java9, where module-info.java lives.
    manifest.attributes("Multi-Release" to "true", "Automatic-Module-Name" to moduleName)
    releases.forEach { (version, sources) ->
        into("META-INF/versions/$version") { from(sources.output) }
    }
}

tasks.named<Jar>("sourcesJar") {
    releases.forEach { (version, sources) ->
        into("META-INF/versions/$version") { from(sources.allSource) }
    }
}

tasks.compileTestJava {
    options.release.set(8)
}

tasks.test {
    classpath = files(coreJar) + sourceSets.test.get().output + configurations.testRuntimeClasspath.get()
}

tasks.named<JavaCompile>("compileJmhJava") {
    options.release.set(17)
    options.errorprone.option("NullAway:CustomInitializerAnnotations", "org.openjdk.jmh.annotations.Setup")
}

tasks.named<JavaCompile>("jmhCompileGeneratedClasses") {
    options.release.set(17)
}

jmh {
    jmhVersion.set(libs.versions.jmh)
    includeTests.set(false)
    includes.set(providers.gradleProperty("jmhInclude").map { listOf(it) }.orElse(emptyList()))
    warmupIterations.set(2)
    warmup.set("250ms")
    iterations.set(3)
    timeOnIteration.set("250ms")
    fork.set(1)
    profilers.set(listOf("gc"))
    failOnError.set(true)
}

tasks.named<Jar>("jmhJar") {
    // Preserve the versioned implementations in the executable benchmark JAR.
    manifest.attributes("Multi-Release" to "true")
    releases.forEach { (version, sources) ->
        into("META-INF/versions/$version") { from(sources.output) }
    }
    exclude("**/module-info.class")
}

tasks.assemble {
    dependsOn("jmhJar")
}

tasks.check {
    dependsOn("jmhClasses")
}
