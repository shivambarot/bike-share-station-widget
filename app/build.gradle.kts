import java.util.Properties

plugins { id("com.android.application") }

// Optional release signing. See "Release signing" in the README; the file and key are never committed.
val signing = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

android {
    namespace = "io.github.shivambarot.bikewidget"
    compileSdk = 36
    defaultConfig {
        applicationId = "io.github.shivambarot.bikewidget"
        minSdk = 24
        // Deliberately 25. Android only delivers the "phone unlocked" broadcast to a
        // manifest receiver in apps targeting 25 or lower. Raising this stops the
        // refresh on unlock unless a permanently running service is added.
        targetSdk = 25
        versionCode = 1
        versionName = "1.0"
    }
    if (signing.isNotEmpty()) {
        signingConfigs.create("release") {
            storeFile = rootProject.file(signing.getProperty("storeFile"))
            storePassword = signing.getProperty("storePassword")
            keyAlias = signing.getProperty("keyAlias")
            keyPassword = signing.getProperty("keyPassword")
        }
        buildTypes.getByName("release").signingConfig = signingConfigs.getByName("release")
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    lint { disable += "ExpiredTargetSdkVersion" }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20250107")
}
