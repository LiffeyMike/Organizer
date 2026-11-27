plugins {
    id("com.organizer.java-conventions")
}

dependencies {
    implementation(project(":application"))
    implementation(project(":domain"))
    implementation(project(":core-config"))
    implementation(project(":adapter-security"))
    implementation(libs.spring.boot.starter.graphql)
    implementation(libs.spring.boot.starter.websocket)

    testImplementation(libs.spring.boot.starter.test)
    testImplementation("org.springframework.boot:spring-boot-starter-graphql-test")
    testImplementation("org.springframework.security:spring-security-core")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
