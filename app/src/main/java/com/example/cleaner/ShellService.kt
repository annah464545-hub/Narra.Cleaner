package com.example.cleaner

import kotlin.system.exitProcess

/** Shizuku経由で「shell」権限のプロセスとして動くサービス。ADBと同じコマンドが使える。 */
class ShellService : IShellService.Stub() {
    override fun destroy() = exitProcess(0)

    override fun exec(command: String): String {
        val p = ProcessBuilder("sh", "-c", command).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor()
        return out.trim()
    }
}
