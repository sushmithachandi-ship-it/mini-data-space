plugins {
    id("org.springframework.boot") version "3.5.0"
    id("io.spring.dependency-management") version "1.1.7"
    kotlin("jvm") version "2.1.20"
    // Kotlin classes are final by default. Spring needs to subclass some of them (proxies),
    // so this plugin opens classes annotated with @Component, @RestController, ...
    kotlin("plugin.spring") version "2.1.20"
    // JPA needs a no-argument constructor on every @Entity. Kotlin classes don't have one,
    // so this plugin generates it.
    kotlin("plugin.jpa") version "2.1.20"
}

group = "demo.dataspace"
version = "0.0.1"

kotlin {
    jvmToolchain(21)
    compilerOptions {
        freeCompilerArgs.addAll("-Xjsr305=strict") // treat Spring's @Nullable annotations as real Kotlin nullability
    }
}

// Hibernate creates lazy-loading proxies by subclassing entities, so entities must not be final.
allOpen {
    annotation("jakarta.persistence.Entity")
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    runtimeOnly("org.postgresql:postgresql")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
    useJUnitPlatform()
}

// Only build the runnable Spring Boot jar, not the extra "plain" jar.
tasks.jar {
    enabled = false
}
