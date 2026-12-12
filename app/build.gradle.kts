import java.net.URI
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

val telegramProperties = Properties().apply {
    val file = rootProject.file("telegram.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

val backendProperties = Properties().apply {
    val file = rootProject.file("backend.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

// Override with -PrideMapTileBaseUrl for a cacheable, OSM-derived HTTPS XYZ tile service.
val rideMapTileBaseUrl = providers.gradleProperty("rideMapTileBaseUrl")
    .orElse("https://tile.openstreetmap.org/")
    .map { value ->
        val uri = URI(value)
        require(uri.scheme == "https" && uri.host != null && uri.userInfo == null && uri.query == null && uri.fragment == null) {
            "rideMapTileBaseUrl must be an HTTPS base URL without credentials, a query, or a fragment"
        }
        uri.toASCIIString().trimEnd('/')
    }

android {
    namespace = "com.ola.companion"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.ola.companion"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "1.1"

        buildConfigField("String", "TELEGRAM_BOT_TOKEN", "\"${telegramProperties.getProperty("botToken", "")}\"")
        buildConfigField("String", "TELEGRAM_CHAT_ID", "\"${telegramProperties.getProperty("chatId", "")}\"")
        buildConfigField("int", "TELEGRAM_LOG_TTL_SECONDS", telegramProperties.getProperty("ttlSeconds", "0"))
        buildConfigField("boolean", "TELEGRAM_FEATURE", "true")
        buildConfigField("boolean", "API_EXPLORER", "true")
        buildConfigField("String", "DATA_BASE_URL", "\"${backendProperties.getProperty("dataBaseUrl", "")}\"")
        buildConfigField("String", "AUTH_BASE_URL", "\"${backendProperties.getProperty("authBaseUrl", "")}\"")
        buildConfigField("String", "MAPS_BASE_URL", "\"${backendProperties.getProperty("mapsBaseUrl", "")}\"")
        buildConfigField("String", "RIDE_MAP_TILE_BASE_URL", "\"${rideMapTileBaseUrl.get()}\"")
    }

    flavorDimensions += "brand"
    productFlavors {
        create("ola") {
            dimension = "brand"
        }
        create("bhola") {
            dimension = "brand"
            applicationId = "com.bhola.companion"
            buildConfigField("boolean", "TELEGRAM_FEATURE", "false")
            buildConfigField("String", "TELEGRAM_BOT_TOKEN", "\"\"")
            buildConfigField("String", "TELEGRAM_CHAT_ID", "\"\"")
            buildConfigField("boolean", "API_EXPLORER", "false")
        }
    }

    signingConfigs {
        if (keystoreProperties.getProperty("storeFile") != null) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources.excludes += setOf(
            "/META-INF/{AL2.0,LGPL2.1}",
            "META-INF/LICENSE",
            "META-INF/LICENSE.txt",
            "META-INF/NOTICE",
            "META-INF/NOTICE.txt",
            "META-INF/INDEX.LIST",
            "META-INF/*.kotlin_module",
            "META-INF/versions/**",
            "DebugProbesKt.bin",
            "org/bouncycastle/pqc/**",
        )
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.security.crypto)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.gson)
    implementation(libs.coil.compose)

    implementation(project(":sola"))
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.2")
    testImplementation("junit:junit:4.13.2")
}
