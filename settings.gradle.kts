plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "falling-sand-sim"

include("sim-core", "sim-api")
