plugins {
    java
    id("org.springframework.boot") version "3.5.3"
    id("io.spring.dependency-management") version "1.1.7"
    jacoco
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
