plugins {
    kotlin("jvm") version "2.3.0"
}

group = "moe.peanutmelonseedbigalmond"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(kotlin("test"))
    implementation("com.badlogicgames.gdx:gdx:1.14.2")
    implementation("com.badlogicgames.gdx:gdx-platform:1.14.2:natives-desktop")
    implementation("com.badlogicgames.gdx:gdx-backend-lwjgl3:1.14.2")
    implementation("com.badlogicgames.gdx:gdx-box2d:1.14.2")
    implementation("com.badlogicgames.gdx:gdx-box2d-platform:1.14.2:natives-desktop")
    implementation("com.esotericsoftware.spine:spine-libgdx:3.8.+")
}

kotlin {
    jvmToolchain(21)
}

tasks.test {
    useJUnitPlatform()
}