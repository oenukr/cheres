plugins {
    `kotlin-dsl`
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
        vendor = JvmVendorSpec.ADOPTIUM
    }
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(libs.detekt.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("cheresDetekt") {
            id = "cheres.detekt"
            implementationClass = "DetektConventionPlugin"
        }
    }
}
