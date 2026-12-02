import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

application {
    // Para iniciar o servidor: ./gradlew :server:run
    // (ou clique na seta verde ao lado de "fun main" em Application.kt)
    mainClass.set("com.example.agendamentos.server.ApplicationKt")
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}
kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

// ./gradlew :server:gerarDadosFake  -> recria server/agendamentos.json com dados fictícios
tasks.register<JavaExec>("gerarDadosFake") {
    group = "application"
    description = "Recria o banco de dados (agendamentos.json) com dados fake"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.example.agendamentos.server.DadosFakeKt")
    workingDir = rootDir
}

tasks.named<JavaExec>("run") {
    workingDir = rootDir
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.netty)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.server.status.pages)
    implementation(libs.ktor.server.call.logging)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.logback.classic)

    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.kotlin.test.junit)
}
