plugins {
    id("formatter-conventions")
    id("kotlin-conventions")
    id("publish-conventions")
    id("test-conventions")
}

val cacheFreeModules =
    setOf(":or-cache", ":engine:map", ":engine:obj-vars", ":engine:routefinder")

if (path !in cacheFreeModules) {
    dependencies {
        implementation(project(":or-cache"))
    }
}
