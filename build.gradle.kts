plugins {
    java
    alias(libs.plugins.shadow)
    alias(libs.plugins.run.paper)
}

group = "com.eren"
version = property("version") as String

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.extendedclip.com/content/repositories/placeholderapi/")
}

configurations.compileClasspath {
    attributes.attribute(org.gradle.api.attributes.java.TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 25)
}
configurations.testCompileClasspath {
    attributes.attribute(org.gradle.api.attributes.java.TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 25)
}
configurations.testRuntimeClasspath {
    attributes.attribute(org.gradle.api.attributes.java.TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 25)
}

dependencies {
    compileOnly(libs.paper.api)
    compileOnly("me.clip:placeholderapi:2.11.6")

    implementation(libs.sqlite.jdbc)
    runtimeOnly(libs.mysql.connector)
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(21)
}

tasks.processResources {
    val props = mapOf("version" to project.version)
    inputs.properties(props)
    filesMatching("plugin.yml") { expand(props) }
}

tasks.shadowJar {
    archiveClassifier.set("")
    relocate("org.sqlite", "com.eren.lobbymanager.libs.sqlite")
    relocate("com.mysql", "com.eren.lobbymanager.libs.mysql")
    relocate("com.google.protobuf", "com.eren.lobbymanager.libs.protobuf")
    exclude("README.md", "README", "CONTRIBUTING.md", "CONTRIBUTING.mc")
}

tasks.named("jar") { enabled = false }
tasks.named("build") { dependsOn("shadowJar") }

tasks.withType<xyz.jpenilla.runpaper.task.RunServer>().configureEach {
    minecraftVersion("26.3")
}
