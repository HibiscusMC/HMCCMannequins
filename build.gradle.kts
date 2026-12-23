plugins {
    id("java")
    alias(libs.plugins.lombok)
    alias(libs.plugins.shadow)
    alias(libs.plugins.run.paper)
}

group = "com.hibiscusmc.hmccmannequins"
version = "1.0.0"

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

repositories {
    maven("https://repo.hibiscusmc.com/releases/")
    maven("https://repo.hypox.studio/releases/")
    maven("https://repo.hypox.studio/snapshots/")

    maven("https://repo.papermc.io/repository/maven-public/")

    mavenCentral()
}

dependencies {
    // Server
    compileOnly(libs.paper.api)
    compileOnly(libs.jetbrains.annotations)
    compileOnly(libs.checker.qual)

    // Plugins
    compileOnly(libs.hmccosmetics) {
        isTransitive = false
    }
    compileOnly(libs.hibiscuscommons) {
        isTransitive = false
    }

    // Storage
    compileOnly(libs.hikaricp)
    compileOnly(libs.h2)
    compileOnly(libs.mariadb)

    // Inject
    implementation(libs.inject)

    // hx-config
    implementation(libs.hx.config.yaml)

    // hx-command
    implementation(libs.hx.command.paper)

    // Test
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.paper.api)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

lombok {
    version = libs.versions.lombok.asProvider()
}

tasks {
    compileJava {
        options.compilerArgs.add("-parameters")
    }

    test {
        useJUnitPlatform()
    }

    processResources {
        filteringCharset = "UTF-8"

        val properties = mapOf(
            "project" to mapOf("version" to project.version.toString()),
            "serverVersion" to libs.versions.minecraft.get(),
            "hikaricpVersion" to libs.versions.hikaricp.get(),
            "h2Version" to libs.versions.h2.get(),
            "mariadbVersion" to libs.versions.mariadb.get()
        )

        inputs.properties(properties)

        filesMatching(listOf("paper-plugin.yml", "libraries.properties")) {
            expand(properties)
        }
    }

    jar {
        enabled = false
    }

    shadowJar {
        archiveBaseName.set(project.name)
        archiveVersion.set(version(project.version.toString()))
        archiveClassifier.set("")

        val main = "${rootProject.group}.libs"

        relocate("team.unnamed.inject", "$main.inject")
        relocate("team.hypox.config", "$main.config")
        relocate("team.hypox.command", "$main.command")
    }

    build {
        dependsOn(shadowJar)
    }

    runServer {
        minecraftVersion(libs.versions.minecraft.get())
        jvmArgs("-Xms2G", "-Xmx2G", "-Dcom.mojang.eula.agree=true")
    }
}

fun version(ver: String): Provider<String> {
    if ((System.getenv("RELEASE") ?: "").isNotEmpty()) {
        return provider { ver }
    }

    val commit = providers.exec {
        commandLine("git", "rev-parse", "--short", "HEAD")
        isIgnoreExitValue = true
    }.standardOutput.asText.map { it.trim() }

    return commit.map { if (it.matches(Regex("[0-9a-f]{4,40}"))) "$ver.dev.$it" else "$ver.dev" }
}