plugins { java }

group = "com.omnessempire"
version = "1.0.0"

repositories {
    maven("https://repo.papermc.io/repository/maven-public/")
    mavenCentral()
}

val paperApi = "io.papermc.paper:paper-api:${property("paperApiVersion")}"

dependencies {
    compileOnly(paperApi)
    testImplementation(paperApi)
    testImplementation("org.junit.jupiter:junit-jupiter:5.13.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    // Bundled with the pinned Paper build; the plugin never downloads or shades it.
    testRuntimeOnly("org.xerial:sqlite-jdbc:3.49.1.0")
}

java { toolchain { languageVersion = JavaLanguageVersion.of(25) } }

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 25
    options.compilerArgs.add("-Xlint:deprecation,unchecked")
}

tasks.processResources {
    val props = mapOf("version" to version.toString(), "minecraftVersion" to project.property("minecraftVersion").toString())
    inputs.properties(props)
    filesMatching("plugin.yml") { expand(props) }
}

tasks.test {
    useJUnitPlatform()
    maxParallelForks = 3
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    testLogging { events("failed", "skipped"); exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
}

val resourcePack = tasks.register<Zip>("resourcePack") {
    group = "build"
    description = "Builds the optional resource pack ZIP."
    archiveFileName = "OmnessVoidFishing-ResourcePack-${project.version}.zip"
    destinationDirectory = layout.buildDirectory.dir("libs")
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
    from("resource-pack")
    from("gui_64") { into("assets/omnessvoidfishing/textures/item/enchant"); include("*.png") }
}
tasks.assemble { dependsOn(resourcePack) }
tasks.test { dependsOn(resourcePack); systemProperty("pack.zip", resourcePack.get().archiveFile.get().asFile.path) }

// Copies the two files a server owner needs to dist/, which is committed.
tasks.register<Copy>("dist") {
    group = "build"
    description = "Copies the tested JAR and resource pack ZIP to dist/."
    dependsOn(tasks.test)
    from(tasks.jar, resourcePack)
    into("dist")
}

tasks.register<JavaExec>("simulateEconomy") {
    group = "verification"
    description = "Simulates solo players with the shipped balance.yml and writes docs/economy-simulation.md."
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass = "com.omnessempire.voidfishing.sim.EconomySimulation"
    args(layout.projectDirectory.file("docs/economy-simulation.md").asFile.path)
}
