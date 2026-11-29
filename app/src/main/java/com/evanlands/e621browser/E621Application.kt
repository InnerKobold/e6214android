package com.evanlands.e621browser

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.evanlands.e621browser.background.BackgroundMonitorScheduler
import com.evanlands.e621browser.data.media.AnimatedGifDecoder
import com.evanlands.e621browser.data.network.E621ApiClient
import com.evanlands.e621browser.data.storage.MediaStorageManager
import com.evanlands.e621browser.data.storage.SettingsRepository
import okio.Path.Companion.toOkioPath

class E621Application : Application(), SingletonImageLoader.Factory {

    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var apiClient: E621ApiClient
        private set
    lateinit var mediaStorageManager: MediaStorageManager
        private set

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(this)
        apiClient = E621ApiClient(settingsRepository)
        mediaStorageManager = MediaStorageManager(this)
        createNotificationChannel()
        BackgroundMonitorScheduler.syncSchedule(this, settingsRepository.current)
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .components {
                add(AnimatedGifDecoder.Factory())
                add(OkHttpNetworkFetcherFactory(callFactory = { apiClient.mediaClient }))
            }
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache").toOkioPath())
                    .maxSizeBytes(250L * 1024L * 1024L)
                    .build()
            }
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID_UPDATES,
            "Followed Tags & Pools Updates",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Alerts when followed artists, tags, or pools have new uploads on e621/e926."
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID_UPDATES = "e621_updates"
    }
}
