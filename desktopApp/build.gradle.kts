import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(compose.desktop.currentOs)
}

compose.desktop {
    application {
        jvmArgs += listOf("-Dskiko.renderApi=SOFTWARE_COMPAT")
        mainClass = "co.yamobil.tattoofonts.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Deb)
            packageName = "co.yamobil.tattoofonts"
            packageVersion = "3.0.0"
        }
    }
}
