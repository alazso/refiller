pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
    id("dev.kikugie.stonecutter") version "0.10.1"
}

rootProject.name = "refiller"

stonecutter {
    create(rootProject) {
        // 26.x breaks ABI between drops, so each drop compiles against its own Minecraft.
        version("26.3-fabric", "26.3").buildscript = "build.fabric.gradle.kts"
        version("26.4.1-fabric", "26.4.1").buildscript = "build.fabric.gradle.kts"

        vcsVersion = "26.3-fabric"
    }
}
