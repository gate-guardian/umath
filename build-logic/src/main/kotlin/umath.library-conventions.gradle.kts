import java.util.Properties

plugins {
    id("umath.java-conventions")
    `java-library`
    `maven-publish`
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

java {
    withSourcesJar()
    withJavadocJar()
}

dependencies {
    testImplementation(platform(libs.findLibrary("junit-bom").get()))
    testImplementation(libs.findLibrary("junit-jupiter").get())
    testRuntimeOnly(libs.findLibrary("junit-platform-launcher").get())
}

val testJavaHome = providers.gradleProperty("testJavaHome").orNull
val testJavaVersion = testJavaHome?.let { home ->
    val release = Properties()
    file("$home/release").reader().use { release.load(it) }
    JavaVersion.toVersion(release.getProperty("JAVA_VERSION").trim('"'))
}

val testRelease = tasks.named<JavaCompile>("compileTestJava").flatMap { it.options.release }
if (testJavaVersion != null) {
    afterEvaluate {
        val release = testRelease.orNull
        if (release != null && testJavaVersion.isCompatibleWith(JavaVersion.toVersion(release))) {
            tasks.named<Test>("test") {
                executable = "$testJavaHome/bin/java"
            }
        }
    }
}

tasks.named<Test>("test") {
    useJUnitPlatform()
}

val artifactName = project.name
val artifactDescription = provider { project.description }
publishing {
    publications.register<MavenPublication>("maven") {
        from(components["java"])
        pom {
            name.set(artifactName)
            description.set(artifactDescription)
            licenses {
                license {
                    name.set("Apache License, Version 2.0")
                    url.set("https://www.apache.org/licenses/LICENSE-2.0")
                }
            }
        }
    }
}
