plugins {
    alias(libs.plugins.monnoel.android.library)
    alias(libs.plugins.monnoel.android.compose)
}

dependencies {
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.material.icons.core)
    api(project(":core:model"))
}
