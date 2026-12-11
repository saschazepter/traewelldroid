package de.hbch.traewelling

import android.app.Application
import android.os.Environment
import androidx.core.content.edit
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.google.android.material.color.DynamicColors
import de.hbch.traewelling.api.AuthManager
import de.hbch.traewelling.api.TraewellingApi
import de.hbch.traewelling.api.interceptors.CoilInterceptor
import de.hbch.traewelling.logging.Logger
import de.hbch.traewelling.util.createLocalizedMapStyleResourceProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.io.files.Path
import okhttp3.OkHttpClient
import org.maplibre.compose.map.DefaultMapRuntime
import org.maplibre.compose.resource.MapRequestInterceptor
import org.maplibre.compose.util.ExperimentalMaplibreComposeApi

class TraewelldroidApplication : Application(), ImageLoaderFactory {

    lateinit var traewellingApi: TraewellingApi
        private set

    @OptIn(ExperimentalMaplibreComposeApi::class)
    override fun onCreate() {
        super.onCreate()
        DynamicColors.applyToActivitiesIfAvailable(this)
        AuthManager.getInstance(this)
        traewellingApi = TraewellingApi(this)

        Logger.getInstance().initialize(this)

        val mapUserAgent = "${BuildConfig.APPLICATION_ID}/${BuildConfig.VERSION_NAME}"
        DefaultMapRuntime.configure {
            cacheFile = Path(cacheDir.resolve("maplibre-cache.db").absolutePath)
            requestInterceptor = MapRequestInterceptor(
                headers = { mapOf("User-Agent" to mapUserAgent) }
            )
            resourceProvider = createLocalizedMapStyleResourceProvider(userAgent = mapUserAgent)
        }

        val migrationPrefs = getSharedPreferences("migrations", MODE_PRIVATE)
        if (!migrationPrefs.getBoolean("osmdroid_cleaned", false)) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    filesDir.resolve("osmdroid").deleteRecursively()
                    getExternalFilesDirs(null).forEach { dir ->
                        dir?.resolve("osmdroid")?.deleteRecursively()
                    }
                    getExternalFilesDirs(Environment.DIRECTORY_PICTURES).forEach { dir ->
                        dir?.resolve("osmdroid")?.deleteRecursively()
                    }
                    cacheDir.resolve("osmdroid").deleteRecursively()
                    externalCacheDirs.forEach { dir ->
                        dir?.resolve("osmdroid")?.deleteRecursively()
                    }
                    migrationPrefs.edit { putBoolean("osmdroid_cleaned", true) }
                } catch (_: Exception) {
                    // Ignore errors during cache cleanup; will retry on next startup
                }
            }
        }
    }

    override fun newImageLoader(): ImageLoader {
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(CoilInterceptor(AuthManager.getInstance(this)))
            .build()

        return ImageLoader.Builder(this)
            .callFactory(okHttpClient)
            .build()
    }
}

