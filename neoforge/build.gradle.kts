@file:Suppress("UnstableApiUsage")

plugins {
    id("dev.architectury.loom-no-remap")
    id("architectury-plugin")
    id("com.gradleup.shadow")
}

val loader = prop("loom.platform")!!
val minecraft: String = stonecutter.current.version
val common: Project = requireNotNull(stonecutter.node.sibling("")?.project) {
    "No common project for $project"
}

version = "${mod.version}-$minecraft-$loader"
base {
    archivesName.set(mod.id)
}
architectury {
    platformSetupLoomIde()
    neoForge()
}

val commonBundle: Configuration by configurations.creating {
    isCanBeConsumed = false
    isCanBeResolved = true
}

val shadowBundle: Configuration by configurations.creating {
    isCanBeConsumed = false
    isCanBeResolved = true
}

configurations {
    compileClasspath.get().extendsFrom(commonBundle)
    runtimeClasspath.get().extendsFrom(commonBundle)
    get("developmentNeoForge").extendsFrom(commonBundle)
}

repositories {
    maven("https://maven.neoforged.net/releases/")
    mavenCentral()
    strictMaven("https://api.modrinth.com/maven", "Modrinth", "maven.modrinth")
    strictMaven("https://maven.blamejared.com", "BlameJared", "mezz.jei", "net.mezzdev.config")
    strictMaven("https://maven.theillusivec4.top", "Curios", "top.theillusivec4.curios")
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraft")
    "neoForge"("net.neoforged:neoforge:${common.mod.dep("neoforge_loader")}")

    localRuntime("mezz.jei:jei-$minecraft-neoforge:${common.mod.dep("jei")}") { isTransitive = false }
    localRuntime("net.mezzdev.config:mezz_config-$minecraft-neoforge:${common.mod.dep("mezz_config")}") { isTransitive = false }
    localRuntime("net.mezzdev.config:mezz_config_gui-$minecraft-neoforge:${common.mod.dep("mezz_config_gui")}") { isTransitive = false }

    compileOnly("top.theillusivec4.curios:curios-neoforge:${common.mod.dep("curios")}")
    compileOnly("maven.modrinth:sophisticated-core:${common.mod.dep("sophisticated_core")}")
    compileOnly("maven.modrinth:sophisticated-backpacks:${common.mod.dep("sophisticated_backpacks")}")
    compileOnly("maven.modrinth:sophisticated-storage:${common.mod.dep("sophisticated_storage")}")
    compileOnly("maven.modrinth:travelersbackpack:${common.mod.dep("travelers_backpack_neoforge")}")

    commonBundle(project(common.path)) { isTransitive = false }
    shadowBundle(project(common.path, "transformProductionNeoForge")) { isTransitive = false }
}

loom {
    runConfigs.all {
        isIdeConfigGenerated = true
        runDir = "../../../run"
    }
}

java {
    withSourcesJar()
    targetCompatibility = JavaVersion.VERSION_25
    sourceCompatibility = JavaVersion.VERSION_25
}

tasks.jar {
    archiveClassifier = "dev"
}

tasks.shadowJar {
    configurations = listOf(shadowBundle)
    archiveClassifier = null
    exclude("fabric.mod.json", "architectury.common.json")
}

tasks.processResources {
    properties(listOf("META-INF/neoforge.mods.toml"),
        "id" to mod.id,
        "name" to mod.name,
        "version" to mod.version,
        "minecraft" to common.mod.prop("mc_dep_forgelike")
    )
}

tasks.assemble {
    dependsOn(tasks.shadowJar)
}

tasks.build {
    group = "versioned"
    description = "Must run through 'chiseledBuild'"
}

tasks.register<Copy>("buildAndCollect") {
    group = "versioned"
    description = "Must run through 'chiseledBuild'"
    from(tasks.shadowJar.get().archiveFile, tasks.named<Jar>("sourcesJar").get().archiveFile)
    into(rootProject.layout.buildDirectory.file("libs/${mod.version}/$loader"))
    dependsOn("build")
}
