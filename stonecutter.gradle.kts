plugins {
    id("dev.kikugie.stonecutter")
    // Minecraft 26.x is unobfuscated, so the plain loom plugin applies with no remapping step.
    id("net.fabricmc.fabric-loom") version "1.20.2" apply false
    id("me.modmuss50.mod-publish-plugin") version "2.2.1" apply false
}

stonecutter active file(".sc_active_version")

tasks.register("chiseledBuild") {
    group = "build"
    description = "Builds and tests every Minecraft version."
    dependsOn(stonecutter.tasks.named("build"))
}
tasks.register("chiseledPublish") {
    group = "publishing"
    description = "Publishes every Minecraft version to Modrinth and CurseForge."
    dependsOn(stonecutter.tasks.named("publishMods"))
}
