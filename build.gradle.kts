plugins {
    id("dev.architectury.loom")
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
    mappings(loom.officialMojangMappings())
    modImplementation("net.fabricmc:fabric-loader:${mod.dep("fabric_loader")}")
    compileOnly("mezz.jei:jei-$minecraft-common-api:${mod.dep("jei")}")
    modCompileOnly("maven.modrinth:just-enough-resources-jer:wtZJoBTD")
    modCompileOnly("maven.modrinth:storagedrawers:R50iQgTX")
    modCompileOnly("maven.modrinth:travelersbackpack:YQ2jBwbk")
}

java {
    withSourcesJar()
    targetCompatibility = JavaVersion.VERSION_21
    sourceCompatibility = JavaVersion.VERSION_21
}

tasks.build {
    group = "versioned"
    description = "Must run through 'chiseledBuild'"
}
