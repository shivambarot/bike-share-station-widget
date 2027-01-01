plugins { id("com.android.application") }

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
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    lint { disable += "ExpiredTargetSdkVersion" }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20250107")
}
