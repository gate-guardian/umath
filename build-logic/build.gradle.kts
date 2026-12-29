plugins {
    `kotlin-dsl`
}

dependencies {
    implementation(libs.gradle.plugin.spotless)
    implementation(libs.gradle.plugin.openjavaformat)
    implementation(libs.gradle.plugin.errorprone)
}
