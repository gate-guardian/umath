import net.ltgt.gradle.errorprone.errorprone
import org.gradle.external.javadoc.StandardJavadocDocletOptions

plugins {
    java
    id("com.diffplug.spotless")
    id("dev.openjavaformat.java-format")
    id("net.ltgt.errorprone")
}

// Keep the root formatter provider distinct from the :umath publication.
group = "dev.gateguardian"

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

spotless {
    java {
        target("src/**/*.java")
    }
}

dependencies {
    compileOnly(libs.findLibrary("jspecify").get())
    errorprone(libs.findLibrary("errorprone-core").get())
    errorprone(libs.findLibrary("nullaway").get())
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-Xlint:all,-options", "-Werror"))
    options.compilerArgs.add("-XDaddTypeAnnotationsToSymbol=true")
    options.errorprone {
        error("NullAway")
        option("NullAway:AnnotatedPackages", "dev.gateguardian.umath")
        option("NullAway:JSpecifyMode", true)
    }
}

tasks.withType<Javadoc>().configureEach {
    (options as StandardJavadocDocletOptions).apply {
        encoding = "UTF-8"
        charSet = "UTF-8"
        addBooleanOption("Xdoclint:all,-missing", true)
        addBooleanOption("Werror", true)
    }
}
