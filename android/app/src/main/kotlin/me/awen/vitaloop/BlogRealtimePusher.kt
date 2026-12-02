package me.awen.vitaloop

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 后台心率补推：用户划掉 App 后 Activity 被销毁，Flutter 侧不再消费手表事件，
 * 但 WatchSyncService 仍保持链路。这里直接把新心率推给 blogapi，
 * 博客的「最后更新」才不会停在最后一次打开 App 的时间。
 *
 * URL/token 由 Dart 在启动时写进本机 settings 表（值来自编译期 --dart-define），
 * 日志里不输出；服务端按 (user_id, timestamp) 去重，与前台推送重叠也安全。
 */
object BlogRealtimePusher {
    private const val TAG = "BlogRealtimePusher"
    private const val PATH = "/api/v1/heart-rate/realtime"
    private val executor = Executors.newSingleThreadExecutor()
    private val configured = AtomicBoolean(false)
    private var baseUrl = ""
    private var token = ""
    private var lastTs = 0L

    fun pushHr(context: Context, tsMs: Long, bpm: Int) {
        if (tsMs <= 0 || bpm <= 0) return
        executor.execute {
            try {
                if (!configured.get() && !loadConfig(context)) return@execute
                synchronized(this) {
                    if (tsMs <= lastTs) return@execute
                    lastTs = tsMs
                }
                post(tsMs, bpm)
            } catch (e: Exception) {
                Log.w(TAG, "push failed: ${e.javaClass.simpleName}")
            }
        }
    }

    private fun loadConfig(context: Context): Boolean {
        val dbFile = File(context.filesDir, "vitaloop.db")
        if (!dbFile.exists()) return false
        var url = ""
        var tok = ""
        try {
            SQLiteDatabase.openDatabase(
                dbFile.path,
                null,
                SQLiteDatabase.OPEN_READWRITE,
            ).use { db ->
                fun read(key: String): String {
                    db.query(
                        "settings",
                        arrayOf("value"),
                        "key = ?",
                        arrayOf(key),
                        null,
                        null,
                        null,
                    ).use { c ->
                        return if (c.moveToFirst()) c.getString(0) ?: "" else ""
                    }
                }
                url = read("blog_api_url")
                tok = read("blog_api_token")
            }
        } catch (e: Exception) {
            Log.w(TAG, "read config failed: ${e.javaClass.simpleName}")
            return false
        }
        if (url.isBlank() || tok.isBlank()) return false
        baseUrl = url.trim().trimEnd('/')
        token = tok.trim()
        configured.set(true)
        return true
    }

    private fun post(tsMs: Long, bpm: Int) {
        val conn = URL(baseUrl + PATH).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Authorization", "Bearer $token")
            conn.setRequestProperty("User-Agent", "Vitaloop/background")
            val body = JSONObject()
                .put("heart_rate", bpm)
                .put("timestamp", tsMs)
                .put("source", "vitaloop")
                .toString()
            conn.outputStream.use { it.write(body.toByteArray()) }
            val code = conn.responseCode
            if (code >= 400) Log.w(TAG, "http $code")
        } finally {
            conn.disconnect()
        }
    }
}
