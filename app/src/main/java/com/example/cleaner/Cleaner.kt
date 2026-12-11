package com.example.cleaner

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

data class CleanResult(val freedBytes: Long, val stopped: List<String>, val log: String)

class Cleaner(private val context: Context) {

    /** 絶対に止めてはいけないもの */
    private val fixedWhitelist = setOf(
        context.packageName,
        "moe.shizuku.privileged.api",
    )

    /** 今使っているランチャーとキーボードは自動で除外 */
    private fun dynamicWhitelist(): Set<String> {
        val home = context.packageManager.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
            PackageManager.MATCH_DEFAULT_ONLY
        )?.activityInfo?.packageName
        val ime = Settings.Secure.getString(
            context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD
        )?.substringBefore('/')
        return setOfNotNull(home, ime)
    }

    suspend fun oneTapClean(userWhitelist: Set<String>): CleanResult = withContext(Dispatchers.IO) {
        val sh = awaitService()
        val log = StringBuilder()
        val before = freeBytes()

        // 1. 全アプリのキャッシュ削除（確認ダイアログなし）
        log.appendLine("▶ キャッシュ削除")
        sh.exec("pm trim-caches 999G").takeIf { it.isNotBlank() }?.let { log.appendLine(it) }

        // 2. 除外リスト以外のユーザーアプリを完全停止（システムアプリには触れない）
        val keep = fixedWhitelist + dynamicWhitelist() + userWhitelist
        val targets = sh.exec("pm list packages -3").lineSequence()
            .map { it.removePrefix("package:").trim() }
            .filter { it.isNotEmpty() && it !in keep }
            .toList()
        log.appendLine("▶ アプリ停止：${targets.size}件")
        targets.chunked(30).forEach { chunk ->
            sh.exec(chunk.joinToString("; ") { "am force-stop $it" })
        }

        // 3. 残ったバックグラウンドプロセスを整理
        log.appendLine("▶ バックグラウンドプロセス終了")
        sh.exec("am kill-all")

        val freed = (freeBytes() - before).coerceAtLeast(0)
        CleanResult(freed, targets, log.toString())
    }

    private fun freeBytes(): Long = StatFs(Environment.getDataDirectory().path).availableBytes

    private suspend fun awaitService(): IShellService {
        ShizukuManager.bind()
        repeat(50) {
            ShizukuManager.service?.let { return it }
            delay(100)
        }
        error("Shizukuのサービスに接続できませんでした")
    }
}
