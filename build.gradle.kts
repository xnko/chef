// AGP bundles an older Kotlin; pin it to the version the Compose and serialization plugins use.
buildscript { dependencies { classpath(libs.kotlin.gradle) } }

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
