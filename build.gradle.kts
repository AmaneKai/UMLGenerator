plugins {
    application
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.ow2.asm:asm-analysis:9.11.1")
    implementation("org.ow2.asm:asm-commons:9.11.1")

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
