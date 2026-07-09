plugins {
    kotlin("jvm") version "1.9.24"
    application
}

dependencies {
    implementation(project(":algorithms"))
    testImplementation(kotlin("test"))
}

application {
    mainClass.set("gui.MainAppKt")
}

tasks.test {
    useJUnitPlatform()
}

kotlin {
    jvmToolchain(17)
}
