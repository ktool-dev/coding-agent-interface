plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

dependencies {
    implementation(project(":core"))
    implementation(project(":opencode"))
    implementation(project(":pi"))
    implementation(libs.kotlinx.coroutines)
    implementation(libs.kotlin.logging)
    implementation(libs.slf4j.simple)
}

application {
    mainClass.set("dev.ktool.codingagent.example.ExampleAppKt")
}

kotlin {
    jvmToolchain(22)
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(22))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(17)
}
