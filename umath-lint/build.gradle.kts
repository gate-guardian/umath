import org.gradle.process.CommandLineArgumentProvider

plugins {
    id("umath.library-conventions")
}

description = "A javac plugin for detecting signed operations on @Unsigned primitives."

tasks.withType<JavaCompile>().configureEach {
    options.release.set(17)
}

val coreJar = configurations.create("coreJar") {
    isCanBeConsumed = false
}

dependencies {
    coreJar(project(":umath"))
}

private class CompilerPaths(
    @get:Classpath val core: FileCollection,
    @get:Classpath val plugin: FileCollection,
) : CommandLineArgumentProvider {
    override fun asArguments() = listOf(
        "-Dumath.jar.path=${core.asPath}",
        "-Dumath.lint.jar.path=${plugin.asPath}",
    )
}

tasks.test {
    jvmArgumentProviders.add(CompilerPaths(coreJar, files(tasks.jar)))
}
