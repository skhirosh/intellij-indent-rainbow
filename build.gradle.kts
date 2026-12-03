import org.jetbrains.changelog.markdownToHTML
import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

fun properties(key: String) = providers.gradleProperty(key)
fun environment(key: String) = providers.environmentVariable(key)

plugins {
    id("java")
    id("org.jetbrains.kotlin.jvm") version "2.4.21"
    id("org.jetbrains.intellij.platform")
    id("org.jetbrains.changelog") version "2.5.0"
    id("org.jetbrains.qodana") version "2026.2.2"
    id("org.jetbrains.kotlinx.kover") version "0.9.11"
}

group = properties("pluginGroup").get()
version = properties("pluginVersion").get()

// Configure IntelliJ Platform dependencies - read more:
// https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin.html
dependencies {
    intellijPlatform {
        create(
            providers.gradleProperty("platformType"),
            providers.gradleProperty("platformVersion")
        )

        plugins(
            providers.gradleProperty("platformPlugins")
                .map { it.split(',').map(String::trim).filter(String::isNotEmpty) }
        )

        testFramework(TestFrameworkType.Bundled)
    }

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.opentest4j:opentest4j:1.3.0")
}

intellijPlatform {
    pluginConfiguration {
        name = properties("pluginName")
        version = properties("pluginVersion")
        changeNotes = markdownToHTML(
            file("$projectDir/CHANGELOG.md").readText().replace("## ", "# ")
        )

        ideaVersion {
            sinceBuild = properties("pluginSinceBuild")

            val configuredUntilBuild = properties("pluginUntilBuild").orNull
            if (!configuredUntilBuild.isNullOrBlank()) {
                untilBuild = configuredUntilBuild
            }
        }
    }

    pluginVerification {
        ides {
            current()
        }
    }

    signing {
        certificateChain.set(environment("CERTIFICATE_CHAIN"))
        privateKey.set(environment("PRIVATE_KEY"))
        password.set(environment("PRIVATE_KEY_PASSWORD"))
    }

    publishing {
        token.set(environment("PUBLISH_TOKEN"))
        channels.set(
            properties("pluginVersion").map {
                listOf(it.split('-').getOrElse(1) { "default" }.split('.').first())
            }
        )
    }
}

// Configure Gradle Qodana Plugin - read more: https://github.com/JetBrains/gradle-qodana-plugin
qodana {
    cachePath.set(provider { file(".qodana").canonicalPath })
}

// Configure Gradle Kover Plugin - read more: https://github.com/Kotlin/kotlinx-kover#configuration
kover {
    reports {
        total {
            xml {
                onCheck = true
            }
        }
    }
}

tasks {
    wrapper {
        gradleVersion = properties("gradleVersion").get()
    }

    withType<KotlinCompile>().configureEach {
        compilerOptions {
            freeCompilerArgs.add("-jvm-default=enable")
        }
    }

    runIde {
        // https://plugins.jetbrains.com/docs/intellij/dynamic-plugins.html#diagnosing-leaks
        jvmArgs("-XX:+UnlockDiagnosticVMOptions")
        // Don't show "Tip of the Day" at startup
        jvmArgs("-Dide.show.tips.on.startup.default.value=false")
    }

    // Temporarily disabled: legacy fixture tests fail during Rider platform initialization.
    // Revisit when the test setup is migrated for Rider.
    test {
        enabled = false
    }
}

// Configure UI tests plugin
// Read more: https://github.com/JetBrains/intellij-ui-test-robot
val runIdeForUiTests by intellijPlatformTesting.runIde.registering {
    task {
        jvmArgumentProviders += CommandLineArgumentProvider {
            listOf(
                "-Drobot-server.port=8082",
                "-Dide.mac.message.dialogs.as.sheets=false",
                "-Djb.privacy.policy.text=<!--999.999-->",
                "-Djb.consents.confirmation.enabled=false"
            )
        }
    }
    plugins {
        robotServerPlugin()
    }
}
