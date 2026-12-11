package com.example.cleaner

import android.content.ComponentName
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import rikka.shizuku.Shizuku

object ShizukuManager {
    private const val REQUEST_CODE = 1001

    @Volatile var service: IShellService? = null
        private set

    fun isRunning(): Boolean = Shizuku.pingBinder()

    fun hasPermission(): Boolean =
        isRunning() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED

    fun requestPermission() = Shizuku.requestPermission(REQUEST_CODE)

    private val args = Shizuku.UserServiceArgs(
        ComponentName(BuildConfig.APPLICATION_ID, ShellService::class.java.name)
    ).daemon(false)
        .processNameSuffix("shell")
        .debuggable(BuildConfig.DEBUG)
        .version(BuildConfig.VERSION_CODE)

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            if (binder != null && binder.pingBinder()) {
                service = IShellService.Stub.asInterface(binder)
            }
        }
        override fun onServiceDisconnected(name: ComponentName?) { service = null }
    }

    fun bind() {
        if (service == null && hasPermission()) Shizuku.bindUserService(args, connection)
    }

    fun unbind() {
        if (isRunning()) Shizuku.unbindUserService(args, connection, true)
        service = null
    }
}
