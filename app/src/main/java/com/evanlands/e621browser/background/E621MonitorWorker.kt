package com.evanlands.e621browser.background

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.evanlands.e621browser.E621Application
import com.evanlands.e621browser.MainActivity
import com.evanlands.e621browser.data.model.E621Host
import java.time.Instant

class E621MonitorWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? E621Application ?: return Result.failure()
        val settingsRepo = app.settingsRepository
        val api = app.apiClient
        val state = settingsRepo.current

        if (!state.enableBackgroundMonitoring) return Result.success()
        if (state.followedTags.isEmpty() && state.followedPools.isEmpty()) return Result.success()

        var newTagPostsTotal = 0
        var newPoolPagesTotal = 0

        for (sub in state.followedTags) {
            var query = sub.query
            if (state.host == E621Host.E926 && !query.contains("rating:")) {
                query += " rating:s"
            }
            val fetched = runCatching { api.fetchPosts(tags = query, page = 1, limit = 45) }
                .getOrNull() ?: continue
            val sorted = fetched.sortedByDescending { it.id }
            val newestId = sorted.firstOrNull()?.id
            val baseline = sub.baselinePostId
            val updated = if (baseline != null) {
                val clearedSet = sub.clearedPostIds.toSet()
                val newUploads = sorted.filter { it.id > baseline && !clearedSet.contains(it.id) }
                newTagPostsTotal += newUploads.size
                sub.copy(
                    lastCheckedAt = Instant.now().toString(),
                    latestObservedPostId = newestId?.let { maxOf(sub.latestObservedPostId ?: baseline, it) }
                        ?: sub.latestObservedPostId
                )
            } else {
                sub.copy(
                    baselinePostId = newestId,
                    latestObservedPostId = newestId,
                    clearedPostIds = emptyList(),
                    lastCheckedAt = Instant.now().toString()
                )
            }
            settingsRepo.updateFollowedSubscription(updated)
        }

        if (state.followedPools.isNotEmpty()) {
            val poolIds = state.followedPools.map { it.poolId }
            val fetchedPools = runCatching { api.fetchPoolsByIds(poolIds) }.getOrDefault(emptyList())
                .associateBy { it.id }
            for (sub in state.followedPools) {
                val pool = fetchedPools[sub.poolId] ?: continue
                val updated = if (sub.baselinePostIds.isEmpty()) {
                    sub.copy(
                        poolName = pool.name,
                        category = pool.category,
                        baselinePostIds = pool.postIds,
                        latestObservedPostIds = pool.postIds,
                        lastCheckedAt = Instant.now().toString()
                    )
                } else {
                    val baselineSet = sub.baselinePostIds.toSet()
                    val newlyAdded = pool.postIds.filterNot { baselineSet.contains(it) }
                    newPoolPagesTotal += newlyAdded.size
                    sub.copy(
                        poolName = pool.name,
                        category = pool.category,
                        latestObservedPostIds = pool.postIds,
                        lastCheckedAt = Instant.now().toString()
                    )
                }
                settingsRepo.updateFollowedPoolSubscription(updated)
            }
        }

        val total = newTagPostsTotal + newPoolPagesTotal
        if (total > 0 && state.showNotifications) {
            postUpdatesNotification(newTagPostsTotal, newPoolPagesTotal)
        }

        return Result.success()
    }

    private fun postUpdatesNotification(tagCount: Int, poolCount: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val dest = if (tagCount >= poolCount) DEST_FOLLOWED_TAGS else DEST_FOLLOWED_POOLS
        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_DESTINATION, dest)
        }
        val pendingOpen = PendingIntent.getActivity(
            applicationContext,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val tagsIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_DESTINATION, DEST_FOLLOWED_TAGS)
        }
        val pendingTags = PendingIntent.getActivity(
            applicationContext,
            101,
            tagsIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val poolsIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_DESTINATION, DEST_FOLLOWED_POOLS)
        }
        val pendingPools = PendingIntent.getActivity(
            applicationContext,
            102,
            poolsIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val parts = buildList {
            if (tagCount > 0) add("$tagCount new tag post${if (tagCount == 1) "" else "s"}")
            if (poolCount > 0) add("$poolCount new pool page${if (poolCount == 1) "" else "s"}")
        }
        val summary = parts.joinToString(" • ")

        val notification = NotificationCompat.Builder(applicationContext, E621Application.CHANNEL_ID_UPDATES)
            .setSmallIcon(android.R.drawable.stat_notify_more)
            .setContentTitle("New e621 Followed Updates")
            .setContentText(summary)
            .setContentIntent(pendingOpen)
            .setAutoCancel(true)
            .addAction(0, "Followed Tags ($tagCount)", pendingTags)
            .addAction(0, "Followed Pools ($poolCount)", pendingPools)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID_UPDATES, notification)
        }
    }

    companion object {
        const val EXTRA_OPEN_DESTINATION = "extra_open_destination"
        const val DEST_FOLLOWED_TAGS = "followed_tags"
        const val DEST_FOLLOWED_POOLS = "followed_pools"
        const val NOTIFICATION_ID_UPDATES = 62101
    }
}
