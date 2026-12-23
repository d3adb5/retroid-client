import java.util.Properties

// Only for this repository's own tests and CI: apps compile the two source roots themselves (README, "Using it").
// protocol/: plain Java, tested on the JVM. client/: compiled against android.jar (ANDROID_HOME or local.properties).
plugins {
    `java-library`
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

sourceSets {
    main { java.setSrcDirs(listOf("protocol/src/main/java")) }
    test { java.setSrcDirs(listOf("protocol/src/test/java")) }
    create("client") { java.setSrcDirs(listOf("client/src/main/java")) }
    create("clientTest") { java.setSrcDirs(listOf("client/src/test/java")) }
}

val androidPlatform = providers.gradleProperty("androidPlatform").getOrElse("android-36")
val androidJar: File = run {
    val local = Properties()
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { local.load(it) }
    val sdk = local.getProperty("sdk.dir") ?: System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT")
        ?: error("No Android SDK: set ANDROID_HOME or sdk.dir in local.properties")
    file("$sdk/platforms/$androidPlatform/android.jar")
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    "clientCompileOnly"(files(androidJar))
    "clientImplementation"(sourceSets.main.get().output)
    "clientTestImplementation"("junit:junit:4.13.2")
    "clientTestImplementation"(sourceSets.main.get().output)
    "clientTestImplementation"(sourceSets["client"].output)
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 11
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror"))
    options.encoding = "UTF-8"
}

// SpecsTest reads them.
tasks.test {
    inputs.files(fileTree("docs"), "README.md").withPathSensitivity(PathSensitivity.RELATIVE)
}

// The client's classes without Android (SessionBook, TabLink): no android.jar here, so they can't start needing it.
val clientTest by tasks.registering(Test::class) {
    testClassesDirs = sourceSets["clientTest"].output.classesDirs
    classpath = sourceSets["clientTest"].runtimeClasspath
}

// The language check: every source also compiles as Java 8 (-Xlint:-options: javac 21 calls release 8 obsolete).
val java8Check by tasks.registering(JavaCompile::class) {
    source(sourceSets.main.get().java, sourceSets["client"].java)
    classpath = files(androidJar)
    destinationDirectory = layout.buildDirectory.dir("java8-check")
    options.release = 8
    options.compilerArgs.addAll(listOf("-Xlint:all,-options", "-Werror"))
    options.encoding = "UTF-8"
}

tasks.check {
    dependsOn(java8Check, clientTest, tasks.named("compileClientJava"))
}
