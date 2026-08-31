plugins {
    java
    application
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(project(":renderer"))
}

application {
    mainClass = "com.example.app.Main"
}

tasks.named<JavaExec>("run") {
    standardInput = System.`in`
}
