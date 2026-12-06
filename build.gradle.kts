plugins {
    id("dev.architectury.loom-no-remap")
    id("architectury-plugin")
}

val minecraft = stonecutter.current.version

version = "${mod.version}+$minecraft"
base {
    archivesName.set("${mod.id}-common")
}

architectury.common(stonecutter.tree.branches.mapNotNull {
    if (stonecutter.current.project !in it) null
    else it.project.prop("loom.platform")
})

repositories {
    strictMaven("https://maven.blamejared.com", "BlameJared", "mezz.jei")
    strictMaven("https://api.modrinth.com/maven", "Modrinth", "maven.modrinth")
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraft")
    implementation("net.fabricmc:fabric-loader:${mod.dep("fabric_loader")}")
    compileOnly("mezz.jei:jei-$minecraft-common-api:${mod.dep("jei")}")
    compileOnly("maven.modrinth:just-enough-resources-jer:${mod.dep("jer_fabric")}")
    compileOnly("maven.modrinth:storagedrawers:${mod.dep("storage_drawers_fabric")}")
    compileOnly("maven.modrinth:travelersbackpack:${mod.dep("travelers_backpack_fabric")}")
}

java {
    withSourcesJar()
    targetCompatibility = JavaVersion.VERSION_25
    sourceCompatibility = JavaVersion.VERSION_25
}

tasks.build {
    group = "versioned"
    description = "Must run through 'chiseledBuild'"
}
