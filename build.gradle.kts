plugins {
    application
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.eclipse.elk:org.eclipse.elk.core:0.12.2")
    implementation("org.eclipse.elk:org.eclipse.elk.alg.layered:0.12.2")
    implementation("org.ow2.asm:asm-commons:9.11.1")
    // ELK needs this at runtime but does not declare it.
    runtimeOnly("org.eclipse.xtext:org.eclipse.xtext.xbase.lib:2.45.0")
    constraints {
        // ELK accepts any Guava from 15 up, so pin one to keep builds repeatable.
        implementation("com.google.guava:guava") { version { strictly("33.8.0-jre") } }
    }

    compileOnly("org.projectlombok:lombok:1.18.48")
    annotationProcessor("org.projectlombok:lombok:1.18.48")
    testCompileOnly("org.projectlombok:lombok:1.18.48")
    testAnnotationProcessor("org.projectlombok:lombok:1.18.48")

    testImplementation("org.junit.jupiter:junit-jupiter:5.14.5")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    mainClass = "umlgen.Main"
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 17
    options.encoding = "UTF-8"
    // Keeps real parameter names visible to reflection.
    options.compilerArgs.add("-parameters")
}

tasks.test {
    useJUnitPlatform()
}
