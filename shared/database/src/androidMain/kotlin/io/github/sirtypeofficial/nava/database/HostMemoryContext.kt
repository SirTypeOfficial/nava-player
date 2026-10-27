// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.database

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.IntentSender
import android.content.ServiceConnection
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.view.Display
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream

@Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
internal class HostMemoryContext : Context() {
    private val dir = File(System.getProperty("java.io.tmpdir"), "nava-room-memory").apply { mkdirs() }

    override fun getApplicationContext(): Context = this

    override fun getDatabasePath(name: String?): File =
        name?.let(::File)?.takeIf { it.isAbsolute } ?: File(dir, name ?: "nava.db")

    override fun getFilesDir(): File = dir

    override fun getCacheDir(): File = dir

    override fun getCodeCacheDir(): File = dir

    override fun getNoBackupFilesDir(): File = dir

    override fun getDataDir(): File = dir

    override fun getPackageName(): String = "io.github.sirtypeofficial.nava"

    override fun getPackageCodePath(): String = ""

    override fun getPackageResourcePath(): String = ""

    override fun getClassLoader(): ClassLoader = javaClass.classLoader!!

    override fun isDeviceProtectedStorage(): Boolean = false

    override fun getSystemService(name: String): Any? = null

    override fun getSystemServiceName(serviceClass: Class<*>): String? = null

    override fun getDir(name: String?, mode: Int): File = dir

    override fun getFileStreamPath(name: String?): File = File(dir, name ?: "file")

    override fun fileList(): Array<String> = emptyArray()

    override fun databaseList(): Array<String> = emptyArray()

    override fun deleteFile(name: String?): Boolean = false

    override fun deleteDatabase(name: String?): Boolean = false

    override fun deleteSharedPreferences(name: String?): Boolean = false

    override fun moveDatabaseFrom(sourceContext: Context?, name: String?): Boolean = false

    override fun moveSharedPreferencesFrom(sourceContext: Context?, name: String?): Boolean = false

    override fun getExternalCacheDir(): File = dir

    override fun getExternalCacheDirs(): Array<File> = emptyArray()

    override fun getExternalFilesDir(type: String?): File = dir

    override fun getExternalFilesDirs(type: String?): Array<File> = emptyArray()

    override fun getExternalMediaDirs(): Array<File> = emptyArray()

    override fun getObbDir(): File = dir

    override fun getObbDirs(): Array<File> = emptyArray()

    override fun createConfigurationContext(overrideConfiguration: Configuration): Context = this

    override fun createContextForSplit(splitName: String?): Context = this

    override fun createDeviceProtectedStorageContext(): Context = this

    override fun createDisplayContext(display: Display): Context = this

    override fun createPackageContext(packageName: String?, flags: Int): Context = this

    override fun checkPermission(permission: String, pid: Int, uid: Int): Int = -1

    override fun checkSelfPermission(permission: String): Int = -1

    override fun checkCallingPermission(permission: String): Int = -1

    override fun checkCallingOrSelfPermission(permission: String): Int = -1

    override fun checkCallingOrSelfUriPermission(uri: Uri?, modeFlags: Int): Int = -1

    override fun checkCallingUriPermission(uri: Uri?, modeFlags: Int): Int = -1

    override fun checkUriPermission(uri: Uri?, pid: Int, uid: Int, modeFlags: Int): Int = -1

    override fun checkUriPermission(
        uri: Uri?,
        readPermission: String?,
        writePermission: String?,
        pid: Int,
        uid: Int,
        modeFlags: Int,
    ): Int = -1

    override fun enforceCallingOrSelfPermission(permission: String, message: String?) = Unit

    override fun enforceCallingOrSelfUriPermission(uri: Uri?, modeFlags: Int, message: String?) = Unit

    override fun enforceCallingPermission(permission: String, message: String?) = Unit

    override fun enforceCallingUriPermission(uri: Uri?, modeFlags: Int, message: String?) = Unit

    override fun enforcePermission(permission: String, pid: Int, uid: Int, message: String?) = Unit

    override fun enforceUriPermission(uri: Uri?, pid: Int, uid: Int, modeFlags: Int, message: String?) = Unit

    override fun enforceUriPermission(
        uri: Uri?,
        readPermission: String?,
        writePermission: String?,
        pid: Int,
        uid: Int,
        modeFlags: Int,
        message: String?,
    ) = Unit

    override fun grantUriPermission(toPackage: String?, uri: Uri?, modeFlags: Int) = Unit

    override fun revokeUriPermission(uri: Uri?, modeFlags: Int) = Unit

    override fun revokeUriPermission(toPackage: String?, uri: Uri?, modeFlags: Int) = Unit

    override fun bindService(service: Intent, conn: ServiceConnection, flags: Int): Boolean = false

    override fun unbindService(conn: ServiceConnection) = Unit

    override fun startService(service: Intent?): ComponentName? = null

    override fun stopService(service: Intent?): Boolean = false

    override fun startForegroundService(service: Intent?): ComponentName? = null

    override fun startInstrumentation(className: ComponentName, profileFile: String?, arguments: Bundle?): Boolean =
        false

    override fun startActivity(intent: Intent?) = Unit

    override fun startActivity(intent: Intent?, options: Bundle?) = Unit

    override fun startActivities(intents: Array<out Intent>?) = Unit

    override fun startActivities(intents: Array<out Intent>?, options: Bundle?) = Unit

    override fun startIntentSender(
        intent: IntentSender?,
        fillInIntent: Intent?,
        flagsMask: Int,
        flagsValues: Int,
        extraFlags: Int,
    ) = Unit

    override fun startIntentSender(
        intent: IntentSender?,
        fillInIntent: Intent?,
        flagsMask: Int,
        flagsValues: Int,
        extraFlags: Int,
        options: Bundle?,
    ) = Unit

    override fun sendBroadcast(intent: Intent?) = Unit

    override fun sendBroadcast(intent: Intent?, receiverPermission: String?) = Unit

    override fun sendBroadcastAsUser(intent: Intent?, user: UserHandle?) = Unit

    override fun sendBroadcastAsUser(intent: Intent?, user: UserHandle?, receiverPermission: String?) = Unit

    override fun sendOrderedBroadcast(intent: Intent?, receiverPermission: String?) = Unit

    override fun sendOrderedBroadcast(
        intent: Intent,
        receiverPermission: String?,
        resultReceiver: BroadcastReceiver?,
        scheduler: Handler?,
        initialCode: Int,
        initialData: String?,
        initialExtras: Bundle?,
    ) = Unit

    override fun sendOrderedBroadcastAsUser(
        intent: Intent?,
        user: UserHandle?,
        receiverPermission: String?,
        resultReceiver: BroadcastReceiver?,
        scheduler: Handler?,
        initialCode: Int,
        initialData: String?,
        initialExtras: Bundle?,
    ) = Unit

    override fun sendStickyBroadcast(intent: Intent?) = Unit

    override fun sendStickyBroadcastAsUser(intent: Intent?, user: UserHandle?) = Unit

    override fun sendStickyOrderedBroadcast(
        intent: Intent?,
        resultReceiver: BroadcastReceiver?,
        scheduler: Handler?,
        initialCode: Int,
        initialData: String?,
        initialExtras: Bundle?,
    ) = Unit

    override fun sendStickyOrderedBroadcastAsUser(
        intent: Intent?,
        user: UserHandle?,
        resultReceiver: BroadcastReceiver?,
        scheduler: Handler?,
        initialCode: Int,
        initialData: String?,
        initialExtras: Bundle?,
    ) = Unit

    override fun removeStickyBroadcast(intent: Intent?) = Unit

    override fun removeStickyBroadcastAsUser(intent: Intent?, user: UserHandle?) = Unit

    override fun registerReceiver(receiver: BroadcastReceiver?, filter: IntentFilter?): Intent? = null

    override fun registerReceiver(receiver: BroadcastReceiver?, filter: IntentFilter?, flags: Int): Intent? = null

    override fun registerReceiver(
        receiver: BroadcastReceiver?,
        filter: IntentFilter?,
        broadcastPermission: String?,
        scheduler: Handler?,
    ): Intent? = null

    override fun registerReceiver(
        receiver: BroadcastReceiver?,
        filter: IntentFilter?,
        broadcastPermission: String?,
        scheduler: Handler?,
        flags: Int,
    ): Intent? = null

    override fun unregisterReceiver(receiver: BroadcastReceiver?) = Unit

    override fun clearWallpaper() = Unit

    override fun setTheme(resid: Int) = Unit

    override fun setWallpaper(bitmap: Bitmap?) = Unit

    override fun setWallpaper(data: InputStream?) = Unit

    override fun openFileInput(name: String?): FileInputStream = error("unused")

    override fun openFileOutput(name: String?, mode: Int): FileOutputStream = error("unused")

    override fun openOrCreateDatabase(name: String?, mode: Int, factory: SQLiteDatabase.CursorFactory?): SQLiteDatabase =
        error("unused")

    override fun openOrCreateDatabase(
        name: String?,
        mode: Int,
        factory: SQLiteDatabase.CursorFactory?,
        errorHandler: DatabaseErrorHandler?,
    ): SQLiteDatabase = error("unused")

    override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences = error("unused")

    override fun getApplicationInfo(): ApplicationInfo = error("unused")

    override fun getAssets(): AssetManager = error("unused")

    override fun getContentResolver(): ContentResolver = error("unused")

    override fun getMainLooper(): Looper = error("unused")

    override fun getPackageManager(): PackageManager = error("unused")

    override fun getResources(): Resources = error("unused")

    override fun getTheme(): Resources.Theme = error("unused")

    override fun getWallpaper(): Drawable = error("unused")

    override fun peekWallpaper(): Drawable = error("unused")

    override fun getWallpaperDesiredMinimumHeight(): Int = 0

    override fun getWallpaperDesiredMinimumWidth(): Int = 0
}
