plugins {
    id("base-conventions")
    id("benchmark-suite")
}

kotlin {
    explicitApi()
}

dependencies {
    api(projects.engine.objVars)
}
