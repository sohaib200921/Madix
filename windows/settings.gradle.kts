pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // مكتبات androidx (التنقل، الأشكال...) منشورة على Google Maven، فيُسأل أولاً
        google()
        mavenCentral()
    }
}

rootProject.name = "MadixNexusWindows"
