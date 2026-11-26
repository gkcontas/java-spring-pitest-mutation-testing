plugins {
    java
    id("org.springframework.boot") version "3.5.3"
    id("io.spring.dependency-management") version "1.1.7"
    jacoco
    id("info.solidsoft.pitest") version "1.19.0"
}

group = "com.gkcontas"
version = "1.0.0"
description = "Order pricing engine used to compare line coverage with mutation testing: a weak and a strong suite over the same code, PIT in the build with a minimum mutation score"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

// The weak suite lives in its own source set, over the same production code, so both
// suites can be measured with the same tools and the same scope.
val weakTest: SourceSet by sourceSets.creating {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}

configurations[weakTest.implementationConfigurationName].extendsFrom(configurations.testImplementation.get())
configurations[weakTest.runtimeOnlyConfigurationName].extendsFrom(configurations.testRuntimeOnly.get())
configurations[weakTest.compileOnlyConfigurationName].extendsFrom(configurations.testCompileOnly.get())

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-actuator")

    implementation("org.flywaydb:flyway-core")
    implementation("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")

    compileOnly("org.projectlombok:lombok")
    annotationProcessor("org.projectlombok:lombok")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.testcontainers:junit-jupiter")
    testImplementation("org.testcontainers:postgresql")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

dependencyManagement {
    imports {
        mavenBom("org.testcontainers:testcontainers-bom:1.21.4")
    }
}

jacoco {
    toolVersion = "0.8.13"
}

tasks.withType<JavaCompile> {
    options.compilerArgs.add("-Xlint:deprecation")
}

tasks.withType<Test> {
    useJUnitPlatform()
}

// ---------------------------------------------------------------------------------
// Two suites, one scope. Coverage and mutation numbers are only comparable when they
// are measured over the same classes: the pure pricing engine.
// ---------------------------------------------------------------------------------

val engineClasses = "com.gkcontas.pricing.engine.*"
val engineTests = "com.gkcontas.pricing.engine.*Test"
val engineClassDirs = sourceSets.main.get().output.classesDirs.asFileTree.matching {
    include("com/gkcontas/pricing/engine/**")
}

val weakTestTask = tasks.register<Test>("weakTest") {
    description = "Runs the weak suite: high line coverage, few killed mutants."
    group = "verification"
    testClassesDirs = weakTest.output.classesDirs
    classpath = weakTest.runtimeClasspath
    shouldRunAfter(tasks.test)
}

tasks.check {
    dependsOn(weakTestTask)
}

tasks.test {
    finalizedBy(tasks.jacocoTestReport)
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    classDirectories.setFrom(engineClassDirs)
    reports {
        xml.required = true
        csv.required = true
        html.required = true
    }
}

val jacocoWeakTestReport = tasks.register<JacocoReport>("jacocoWeakTestReport") {
    description = "Line and branch coverage of the engine under the weak suite."
    group = "verification"
    dependsOn(weakTestTask)
    executionData(weakTestTask.get())
    sourceSets(sourceSets.main.get())
    classDirectories.setFrom(engineClassDirs)
    reports {
        xml.required = true
        csv.required = true
        html.required = true
    }
}

weakTestTask.configure { finalizedBy(jacocoWeakTestReport) }

// ---------------------------------------------------------------------------------
// PIT. The gate runs on the strong suite as part of `check`.
// ---------------------------------------------------------------------------------

val pitMutators = (findProperty("pitMutators") as String?) ?: "DEFAULTS"
// -PpitScope=all mutates the whole application and runs the integration tests under
// PIT too. Not a gate: it exists to measure why the gate is scoped to the engine.
val pitWholeApp = findProperty("pitScope") == "all"
val toolchainJava = javaToolchains.launcherFor {
    languageVersion = JavaLanguageVersion.of(21)
}.map { it.executablePath }

pitest {
    pitestVersion = "1.30.2"
    junit5PluginVersion = "1.2.3"
    targetClasses = setOf(if (pitWholeApp) "com.gkcontas.pricing.*" else engineClasses)
    targetTests = setOf(if (pitWholeApp) "com.gkcontas.pricing.*Test" else engineTests)
    // Integration tests boot Spring and a Postgres container: run under PIT they are
    // restarted in every minion and multiply the cost for code the engine tests
    // already cover.
    excludedTestClasses = if (pitWholeApp) emptySet() else setOf("*IntegrationTest")
    excludedClasses = setOf("com.gkcontas.pricing.PricingApplication")
    mutators = setOf(pitMutators)
    threads = 4
    outputFormats = setOf("HTML", "XML", "CSV")
    timestampedReports = false
    exportLineCoverage = true
    // Minions are forked with this JVM. Without it they inherit the Gradle daemon's
    // java, which on this machine cannot load classes compiled for 21.
    jvmPath = layout.file(toolchainJava.map { it.asFile })
    // No enableDefaultIncrementalAnalysis: since PIT 1.2x the history store is part of
    // the commercial Arcmutate plugins, and turning it on with open-source PIT aborts
    // the run ("no history plugin has been installed").
    // Below the current score with room for one equivalent mutant per ~20, not 100:
    // equivalent mutants cannot be killed, and a 100% gate pushes people to bend the
    // code around the tool instead of testing it.
    mutationThreshold = if (pitWholeApp) 0 else 95
}

tasks.check {
    dependsOn(tasks.named("pitest"))
}

// The weak suite through PIT's command line, same scope and mutators, no threshold:
// it exists to be compared, not to gate anything.
val pitestRuntime by configurations.creating
dependencies {
    pitestRuntime("org.pitest:pitest-command-line:1.30.2")
    pitestRuntime("org.pitest:pitest-junit5-plugin:1.2.3")
}

tasks.register<JavaExec>("pitestWeak") {
    description = "Mutation testing of the engine against the weak suite."
    group = "verification"
    dependsOn(tasks.named("weakTestClasses"))
    javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(21) }
    mainClass = "org.pitest.mutationtest.commandline.MutationCoverageReport"
    classpath = pitestRuntime + weakTest.runtimeClasspath
    val reportDir = layout.buildDirectory.dir("reports/pitest-weak")
    inputs.property("mutators", pitMutators)
    inputs.files(sourceSets.main.get().output.classesDirs)
    outputs.dir(reportDir)
    argumentProviders.add(CommandLineArgumentProvider {
        listOf(
            "--targetClasses", engineClasses,
            "--targetTests", engineTests,
            "--sourceDirs", sourceSets.main.get().java.srcDirs.joinToString(","),
            // Without it PIT looks for target classes on the whole classpath, and the
            // engine.* glob also matches the test classes living in the same package:
            // it would mutate the tests themselves and inflate every number.
            "--mutableCodePaths", sourceSets.main.get().output.classesDirs.joinToString(","),
            "--reportDir", reportDir.get().asFile.absolutePath,
            "--mutators", pitMutators,
            "--threads", "4",
            "--outputFormats", "HTML,XML,CSV",
            "--timestampedReports", "false",
        )
    })
}
