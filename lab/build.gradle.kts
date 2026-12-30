// Tries the vision model on photos on this PC. Not part of the app.
plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

kotlin { jvmToolchain(21) }
application { mainClass.set("LabKt") }

dependencies {
    implementation(project(":engine"))
    implementation(libs.litertlm.jvm)
}
