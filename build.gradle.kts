plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.kover)
}

// Coverage is measured on logic only. Compose UI, Hilt wiring and generated code are left out.
dependencies {
    kover(project(":domain"))
    kover(project(":data"))
    kover(project(":feature:album"))
    kover(project(":feature:albums"))
    kover(project(":feature:detail"))
}

kover {
    currentProject {
        createVariant("logic") {}
    }
    reports {
        filters {
            excludes {
                annotatedBy("androidx.compose.runtime.Composable")
                classes(
                    "*ComposableSingletons*",
                    "*.BuildConfig",
                    // Files that hold only composables
                    "*ScreenKt*",
                    "*ItemKt*",
                    "*ImageKt*",
                    "*NavigationKt*",
                    "*_Factory",
                    "*_Impl*",
                    "*_Factory$*",
                    "*_HiltModules*",
                    "*_Provide*Factory*",
                    "*\$\$serializer",
                )
                packages("*.di", "dagger.hilt.internal", "hilt_aggregated_deps")
            }
        }
        variant("logic") {
            verify {
                rule("Logic is at least 85% covered") {
                    minBound(85)
                }
            }
        }
    }
}
