package com.example.cleaner

import android.os.Bundle
import android.text.format.Formatter
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {

    private var status by mutableStateOf("確認中…")
    private var ready by mutableStateOf(false)
    private var showList by mutableStateOf(false)
    private lateinit var store: WhitelistStore

    private val binderListener = Shizuku.OnBinderReceivedListener { refresh() }
    private val binderDeadListener = Shizuku.OnBinderDeadListener { refresh() }
    private val permListener = Shizuku.OnRequestPermissionResultListener { _, _ -> refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = WhitelistStore(this)
        Shizuku.addBinderReceivedListenerSticky(binderListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permListener)
        val cleaner = Cleaner(this)
        setContent {
            MaterialTheme(
                colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            ) {
                Surface(Modifier.fillMaxSize()) {
                    BackHandler(enabled = showList) { showList = false }
                    if (showList) WhitelistScreen(store) { showList = false }
                    else Screen(cleaner)
                }
            }
        }
    }

    override fun onResume() { super.onResume(); refresh() }

    override fun onDestroy() {
        Shizuku.removeBinderReceivedListener(binderListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Shizuku.removeRequestPermissionResultListener(permListener)
        ShizukuManager.unbind()
        super.onDestroy()
    }

    private fun refresh() {
        ready = ShizukuManager.hasPermission()
        status = when {
            !ShizukuManager.isRunning() -> "未起動（Shizukuアプリで起動してください）"
            !ready -> "権限がありません"
            else -> "接続OK"
        }
        if (ready) ShizukuManager.bind()
    }

    @Composable
    private fun Screen(cleaner: Cleaner) {
        val scope = rememberCoroutineScope()
        var running by remember { mutableStateOf(false) }
        var log by remember { mutableStateOf("") }

        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Narra.Cleaner  v${BuildConfig.VERSION_NAME}", fontSize = 24.sp)
            Text("Shizuku：$status")
            if (!ready && ShizukuManager.isRunning()) {
                OutlinedButton(onClick = { ShizukuManager.requestPermission() }) {
                    Text("Shizukuの権限を許可する")
                }
            }
            Button(
                enabled = ready && !running,
                modifier = Modifier.fillMaxWidth().height(96.dp),
                onClick = {
                    running = true
                    scope.launch {
                        log = runCatching { cleaner.oneTapClean(store.load()) }.fold(
                            onSuccess = {
                                val size = Formatter.formatFileSize(this@MainActivity, it.freedBytes)
                                "✅ $size 解放／${it.stopped.size}アプリ停止\n\n${it.log}"
                            },
                            onFailure = { "❌ ${it.message}" }
                        )
                        running = false
                    }
                }
            ) {
                Text(if (running) "クリーニング中…" else "ワンタップ クリーン", fontSize = 22.sp)
            }
            OutlinedButton(
                onClick = { showList = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("除外アプリを選ぶ（${store.load().size}件）")
            }
            Text(log, Modifier.verticalScroll(rememberScrollState()))
        }
    }
}
