plugins {
    kotlin("jvm")
    `maven-publish`
}

dependencies {
    // Only need OkHttp for the Interceptor interface
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
}

kotlin {
    jvmToolchain(17)
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
            artifactId = "oklog-no-op"
        }
    }
}
