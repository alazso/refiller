plugins {
    id("net.fabricmc.fabric-loom")
    id("me.modmuss50.mod-publish-plugin")
}

val mcVersion = project.name.substringBeforeLast("-")
fun dep(key: String): String = property("${key}_$mcVersion") as String

// 26.x breaks ABI between drops, so a jar declares only its own drop. The trailing hyphen also
// excludes the next drop's prereleases.
val nextMc = mcVersion.split(".").let { "${it[0]}.${it[1].toInt() + 1}" }
val fabricMcRange = ">=$mcVersion <$nextMc-"

val modId = property("mod_id").toString()
val modName = property("mod_name").toString()
val modVersion = property("version").toString()
version = "$modVersion+$mcVersion"
group = property("mod_group")!!
base { archivesName = modId }

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/")
    maven("https://maven.shedaniel.me/")
    maven("https://maven.terraformersmc.com/releases/")
    maven("https://maven.nucleoid.xyz/") {
        content { includeGroup("eu.pb4") }
    }
    maven("https://repo.faststats.dev/releases") {
        content { includeGroup("dev.faststats.metrics") }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$mcVersion")
    implementation("net.fabricmc:fabric-loader:${dep("fabric_loader")}")
    implementation("net.fabricmc.fabric-api:fabric-api:${dep("fabric_api")}")
    compileOnly("com.terraformersmc:modmenu:${dep("modmenu")}")
    compileOnly("me.shedaniel.cloth:cloth-config-fabric:${dep("cloth")}")
    localRuntime("com.terraformersmc:modmenu:${dep("modmenu")}")
    localRuntime("me.shedaniel.cloth:cloth-config-fabric:${dep("cloth")}")
    // Claim mods ship Common Protection API inside their own jars; Refiller only calls it when present.
    compileOnly("eu.pb4:common-protection-api:${property("common_protection_api_version")}")
    localRuntime("eu.pb4:common-protection-api:${property("common_protection_api_version")}")
    // The FastStats artifact is a mod (id "faststats") and ships jar-in-jar.
    implementation("dev.faststats.metrics:fabric:${dep("faststats_fabric")}")
    include("dev.faststats.metrics:fabric:${dep("faststats_fabric")}")

    testImplementation("net.fabricmc:fabric-loader-junit:${dep("fabric_loader")}")
    testImplementation("org.junit.jupiter:junit-jupiter:${property("junit_version")}")
    testImplementation("org.assertj:assertj-core:${property("assertj_version")}")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// Fabric Loader's JUnit launcher writes mods/ and logs/ into the working directory.
val junitRunDir = layout.buildDirectory.dir("junit")
tasks.test {
    useJUnitPlatform()
    systemProperty("faststats.enabled", "false")
    workingDir = junitRunDir.get().asFile
    doFirst { junitRunDir.get().asFile.mkdirs() }
}

// Adds the gametest source set and the gameTest run, and makes check depend on that run.
fabricApi {
    configureTests {
        createSourceSet = true
        modId = "$modId-gametest"
        enableClientGameTests = false
    }
}

dependencies {
    "gametestCompileOnly"("eu.pb4:common-protection-api:${property("common_protection_api_version")}")
}

// Dev runs send nothing unless -Pfaststats (or -Pfaststats=true) is passed. The GameTest server
// starts on a fresh run directory, which FastStats treats as a first run, so it never sends.
val sendFastStats = providers.gradleProperty("faststats").map { it.isEmpty() || it.toBoolean() }.getOrElse(false)
loom {
    runs {
        configureEach {
            if (!sendFastStats) {
                vmArg("-Dfaststats.enabled=false")
            }
        }
        named("gameTest") {
            systemProperties.put("fabric-api.gametest.report-file",
                layout.buildDirectory.file("reports/gametest/TEST-gametest.xml").map { it.asFile.absolutePath })
            providers.gradleProperty("gameTestFilter").orNull?.let {
                systemProperties.put("fabric-api.gametest.filter", it)
            }
        }
    }
}

// Loom clears only the client test run directory. The server run would keep its config and world.
val cleanGameTestRun = tasks.register<Delete>("cleanGameTestRun") {
    delete(layout.buildDirectory.dir("run/gameTest"))
}
tasks.named("runGameTest") {
    dependsOn(cleanGameTestRun)
}

val resourceProps = mapOf(
    "version" to project.version.toString(),
    "fabric_loader_version" to property("fabric_loader_min").toString(),
    "fabric_minecraft_version_range" to fabricMcRange,
)
tasks.processResources {
    inputs.properties(resourceProps)
    filesMatching("fabric.mod.json") {
        expand(resourceProps)
    }
}

tasks.jar {
    from(rootProject.file("LICENSE")) {
        rename { "LICENSE_$modId" }
    }
}

publishMods {
    // Loom does not remap on 26.x, so the jar task output is the final artifact.
    file = tasks.named<org.gradle.api.tasks.bundling.AbstractArchiveTask>("jar").flatMap { it.archiveFile }
    type = me.modmuss50.mpp.ReleaseType.STABLE
    modLoaders.add("fabric")
    displayName = "$modName $modVersion (Fabric $mcVersion)"
    version = project.version.toString()
    changelog = providers.environmentVariable("RELEASE_CHANGELOG")
        .filter { it.isNotBlank() }
        .orElse("See https://github.com/${property("github_repo")}/blob/main/CHANGELOG.md")
    dryRun = providers.environmentVariable("MODRINTH_TOKEN").getOrNull() == null

    modrinth {
        accessToken = providers.environmentVariable("MODRINTH_TOKEN")
        projectId = property("modrinth_id").toString()
        minecraftVersions.add(mcVersion)
        requires("fabric-api")
        optional("cloth-config")
        optional("modmenu")
    }
    curseforge {
        accessToken = providers.environmentVariable("CURSEFORGE_API_KEY")
        projectId = property("curseforge_id").toString()
        minecraftVersions.add(mcVersion)
        client = true
        server = true
        requires { slug = "fabric-api" }
        optional { slug = "cloth-config" }
        optional { slug = "modmenu" }
    }
    providers.environmentVariable("DISCORD_WEBHOOK").orNull?.takeIf { it.isNotBlank() }?.let { hook ->
        discord {
            webhookUrl = hook
            username = "$modName Updates"
        }
    }
}
