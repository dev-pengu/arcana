val libs = the<org.gradle.accessors.dm.LibrariesForLibs>()
val forge = the<org.gradle.accessors.dm.LibrariesForForge>()

dependencies {
    "compileOnly"(libs.jetbrains.annotations)
    "apiCompileOnly"(libs.jetbrains.annotations)

    // Registrate
    "jarJar"("modApi"(forge.registrate.get())!!)

    // Configuration
    "jarJar"("modApi"(forge.configuration.get())!!)

    // Mixin (& Extras)
    "annotationProcessor"(variantOf(libs.mixin) { classifier("processor") })
    "annotationProcessor"(forge.mixinExtras.common)
    "api"(forge.mixinExtras.common)
    "jarJar"(forge.mixinExtras.forge)

    // Recipe Viewers
    "modCompileOnly"(forge.bundles.jei)
    "modCompileOnly"(forge.bundles.rei)
    "compileOnly"(forge.clothBasicMath)
    "modCompileOnly"(forge.architectury)
    "modCompileOnly"(forge.emi)

    // WAILA-likes
    "modCompileOnly"(forge.theoneprobe)
    "modCompileOnly"(forge.jade)

    // Curios
    "modCompileOnly"(variantOf(forge.curios) { classifier("api") })


    // Client Runtime
    "modLocalRuntime"(forge.ae2)
    "modLocalRuntime"(forge.curios)
// WAILA likes - uncomment whichever one you want to use //
//    "modLocalRuntime"(forge.theoneprobe)
    "modLocalRuntime"(forge.jade)

    // Runtime Recipe Viewers - uncomment whichever one you want to use //
    "modLocalRuntime"(forge.emi)
//    "modLocalRuntime"(forge.jei.forge.impl)


    // Clean Client
    "modCleanLocalRuntime"(forge.theoneprobe)
    "modCleanLocalRuntime"(forge.emi)

    "testImplementation"("org.jetbrains.kotlin:kotlin-stdlib-jdk8")
    // Unit tests (JUnit 5)
    "testImplementation"(platform(libs.junit.bom))
    "testImplementation"(libs.junit.jupiter)
    "testRuntimeOnly"(libs.junit.platform.launcher)
}