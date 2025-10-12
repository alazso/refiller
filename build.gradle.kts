plugins {
    id("fabric-loom") version "1.11-SNAPSHOT"
    id("pl.allegro.tech.build.axion-release") version "1.18.15"
    java
}

scmVersion {
    tag {
        prefix.set("v")
    }
    useHighestVersion.set(true)
}

group = property("maven_group")!!
version = scmVersion.version

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(property("java_version").toString()))
    withSourcesJar()
}

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/")
    maven("https://maven.shedaniel.me/") // cloth-config
    maven("https://maven.terraformersmc.com/") // modmenu
}

dependencies {
    val minecraftVersion = property("minecraft_version") as String
    val yarnMappings = property("yarn_mappings") as String
    val loaderVersion = property("loader_version") as String
    val fabricApiVersion = property("fabric_api_version") as String

    minecraft("com.mojang:minecraft:$minecraftVersion")
    mappings("net.fabricmc:yarn:$yarnMappings:v2")
    modImplementation("net.fabricmc:fabric-loader:$loaderVersion")
    modImplementation("net.fabricmc.fabric-api:fabric-api:$fabricApiVersion")

    // Optional UI config (compileOnly so Refiller runs fine without them)
    modCompileOnly("me.shedaniel.cloth:cloth-config-fabric:15.0.130")
    modCompileOnly("com.terraformersmc:modmenu:11.0.0")
}

tasks.processResources {
    filesMatching("fabric.mod.json") {
        expand(
            "version" to project.version,
            "modid" to project.property("mod_id")!!,
            "name" to project.property("mod_name")!!
        )
    }
}

