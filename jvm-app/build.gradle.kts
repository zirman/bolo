import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    application
    kotlin("jvm")
}
group = "dev.robch.bolo"
version = "1.0-SNAPSHOT"
kotlin {
    jvmToolchain {
        languageVersion.set(JavaLanguageVersion.of(libs.versions.jvmToolchain.get()))
        @Suppress("UnstableApiUsage")
        vendor.set(JvmVendorSpec.JETBRAINS)
    }
    compilerOptions {
        extraWarnings.set(true)
        jvmTarget = JvmTarget.fromTarget(libs.versions.jvmTarget.get())
    }
}
application {
    mainClass.set("server.MainKt")
}
val generatedOutput: NamedDomainObjectProvider<Configuration> = configurations.register("generatedOutput") {
    isCanBeConsumed = false
    isCanBeResolved = true
}
dependencies {
    implementation(project(":client"))
    generatedOutput(project(":client")) {
        targetConfiguration = "distribution"
    }
    implementation(project(":server"))
    generatedOutput(project(":server")) {
        targetConfiguration = "distribution"
    }
}
val copyGeneratedOutput: TaskProvider<Copy> = tasks.register("jvmAppOutput", Copy::class) {
    description = "Copy generated output"
    from(generatedOutput)
    into(project.layout.buildDirectory.dir("generatedOutput"))
}
sourceSets.main.configure { resources.srcDir(copyGeneratedOutput) }
