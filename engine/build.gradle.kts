plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    testImplementation(libs.junit)
}

tasks.test {
    // The test suite generates 10,000 puzzles and validates the 1,000 shipped levels.
    maxHeapSize = "1g"
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

/** Regenerates and re-validates app/src/main/assets/levels/classic_v1.txt. */
tasks.register<JavaExec>("exportLevels") {
    group = "arrovexa"
    description = "Generates, validates and writes the shipped classic level pack."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.mobitech.arrovexa.game.levels.LevelPackExporter")
    workingDir = rootProject.projectDir
    args("app/src/main/assets/levels/classic_v1.txt")
}
