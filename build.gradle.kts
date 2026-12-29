plugins {
    // Load shared convention plugin classes on the root classloader so
    // root-level formatter providers are registered only once.
    id("umath.java-conventions") apply false
}
