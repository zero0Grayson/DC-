// Top-level build file where you can add configuration options common to all sub-projects/modules.

// Build tooling only: the Android Gradle Plugin, Kotlin plugin and Spotless still resolve these
// transitive buildscript dependencies at versions with published advisories. They never ship in
// the APK, but pinning the classpath to the latest patched releases keeps the dependency graph
// clean until the plugins themselves move past them.
buildscript {
    configurations.classpath {
        resolutionStrategy {
            force(
                "com.google.guava:guava:33.8.0-jre",
                "org.apache.commons:commons-lang3:3.22.0",
                "org.apache.httpcomponents:httpclient:4.5.14",
                "org.apache.httpcomponents:httpmime:4.5.14",
                "org.bitbucket.b_c:jose4j:0.9.7",
                "org.bouncycastle:bcpkix-jdk18on:1.87",
                "org.bouncycastle:bcprov-jdk18on:1.87",
                "org.bouncycastle:bcutil-jdk18on:1.87",
                "org.jdom:jdom2:2.0.6.1",
            )
        }
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.spotless)
}

// AGP resolves its lint tool classpath per module (`androidLintTool`), outside the root buildscript
// classpath, so the same overrides are applied to project configurations too. Keep this list in
// sync with the one above.
allprojects {
    configurations.configureEach {
        resolutionStrategy {
            force(
                "com.google.guava:guava:33.8.0-jre",
                "org.apache.commons:commons-lang3:3.22.0",
                "org.apache.httpcomponents:httpclient:4.5.14",
                "org.apache.httpcomponents:httpmime:4.5.14",
                "org.bitbucket.b_c:jose4j:0.9.7",
                "org.bouncycastle:bcpkix-jdk18on:1.87",
                "org.bouncycastle:bcprov-jdk18on:1.87",
                "org.bouncycastle:bcutil-jdk18on:1.87",
                "org.jdom:jdom2:2.0.6.1",
            )
        }
    }
}

// Mirrors the [*.{kt,kts}] section of .editorconfig. Spotless does not pick that file up on
// its own, and ktlint would otherwise fall back to its built-in defaults.
val ktlintProperties =
    mapOf(
        "ktlint_code_style" to "ktlint_official",
        "max_line_length" to "100",
        // Compose composables are PascalCase by convention; without this ktlint's function-naming
        // rule rejects every @Composable.
        "ktlint_function_naming_ignore_when_annotated_with" to "Composable",
    )

spotless {
    kotlin {
        target("app/src/**/*.kt")
        ktlint().editorConfigOverride(ktlintProperties)
    }
    kotlinGradle {
        target("*.gradle.kts", "app/*.gradle.kts")
        ktlint().editorConfigOverride(ktlintProperties)
    }
    format("misc") {
        target("**/*.md", "**/*.yml", "**/*.yaml", "**/*.toml")
        targetExclude("**/build/**", "**/.gradle/**", "**/.artifacts/**")
        trimTrailingWhitespace()
        endWithNewline()
    }
}
