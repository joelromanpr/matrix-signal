plugins {
    java
    id("org.jetbrains.intellij.platform") version "2.20.1"
}

group = "com.joelromanpr.intellij.matrix"

repositories {
    mavenCentral()
    intellijPlatform { defaultRepositories() }
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

dependencies {
    intellijPlatform {
        val localIde = providers.gradleProperty("localIde").orNull
        if (localIde != null) local(localIde) else intellijIdea("2026.2.7")
        pluginVerifier("1.411")
    }
    testImplementation(platform("org.junit:junit-bom:6.0.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

intellijPlatform {
    pluginVerification {
        ides { current() }
    }

    pluginConfiguration {
        ideaVersion {
            sinceBuild = "262"
            untilBuild = "263.*"
        }
    }
}

tasks.verifyPlugin { offline = true }
tasks.test { useJUnitPlatform() }

tasks.jar {
    from("LICENSE") { into("META-INF") }
}
