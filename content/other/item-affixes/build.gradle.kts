plugins {
    id("base-conventions")
    id("game-cache-test-conventions")
}

dependencies {
    implementation(projects.api.death)
    implementation(projects.api.pluginCommons)
    testImplementation(libs.rsprot.api)
    testImplementation(projects.api.invStorage)
    testImplementation(projects.api.registry)
    testImplementation(projects.api.testing.testCapture)
}
