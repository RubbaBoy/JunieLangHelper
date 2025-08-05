plugins {
    id("java")
    id("org.jetbrains.kotlin.jvm") version "2.1.0"
    id("org.jetbrains.intellij.platform") version "2.5.0"
}

group = "is.yarr.junielanghelper"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
    maven { url = uri("https://packages.jetbrains.team/maven/p/ij/intellij-dependencies") }
    maven { url = uri("https://jitpack.io") }
    intellijPlatform {
        defaultRepositories()
    }
}

// Configure IntelliJ Platform Gradle Plugin
// Read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin.html
dependencies {

    intellijPlatform {
        create("IC", "251.27812.49", useInstaller = false)
        testFramework(org.jetbrains.intellij.platform.gradle.TestFrameworkType.Platform)

        // Add Grammar-Kit plugin dependency
        plugin("org.jetbrains.idea.grammar:2023.3")
        plugin("org.jetbrains.junie:251.204.141")
    }

    // MCP Java SDK dependencies
    implementation("com.github.modelcontextprotocol:java-sdk:v0.11.0")
    
    // Embedded Tomcat for servlet container
    implementation("org.apache.tomcat.embed:tomcat-embed-core:11.0.8")
    implementation("org.apache.tomcat.embed:tomcat-embed-el:10.1.19")
    implementation("org.apache.tomcat.embed:tomcat-embed-websocket:10.1.19")
    
    // Jackson for JSON processing
    implementation("com.fasterxml.jackson.core:jackson-databind:2.16.1")
    
    // SLF4J for logging
    implementation("org.slf4j:slf4j-api:2.0.11")
}

intellijPlatform {
    pluginConfiguration {
        ideaVersion {
            sinceBuild = "251"
        }

        changeNotes = """
            Initial version
        """.trimIndent()
    }
}

tasks {
    // Set the JVM compatibility versions
    withType<JavaCompile> {
        sourceCompatibility = "21"
        targetCompatibility = "21"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
    }
}
