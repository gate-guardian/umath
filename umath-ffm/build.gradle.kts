plugins {
    id("umath.library-conventions")
}

description = "Unsigned integer I/O for Java 22+ memory segments."

tasks.withType<JavaCompile>().configureEach {
    options.release.set(22)
}

dependencies {
    api(project(":umath"))
}
