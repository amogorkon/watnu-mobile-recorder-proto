plugins {
    // Minimal top-level config pulled from prototype
}

plugins.withType<JavaBasePlugin>().configureEach {
    extensions.configure<JavaPluginExtension> {
        // Use Java 21 toolchain if available on the machine (matches local `java -version`).
        toolchain.languageVersion.set(JavaLanguageVersion.of(21))
    }
}
