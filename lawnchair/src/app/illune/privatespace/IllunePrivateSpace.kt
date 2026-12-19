package app.illune.privatespace

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.LauncherApps
import android.content.pm.LauncherUserInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import android.util.Log
import androidx.annotation.RequiresApi
import com.android.launcher3.LauncherAppState
import com.android.launcher3.R
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * The system option "Hide private space when it's locked".
 *
 * The launcher of the system reads it from a hidden setting that a third-party launcher can't read.
 * Since Android 16, the system gives it to the default launcher through
 * [LauncherUserInfo.getUserConfig], and tells it when it changes. When that isn't available,
 * Illune offers its own option in the app drawer settings.
 */
object IllunePrivateSpace {

    private const val TAG = "IllunePrivateSpace"

    /** [LauncherUserInfo.PRIVATE_SPACE_ENTRYPOINT_HIDDEN] (Android 16). */
    private const val KEY_ENTRYPOINT_HIDDEN = "private_space_entrypoint_hidden"

    private const val PREFS_NAME = "illune_prefs"
    private const val PREF_HIDE_WHEN_LOCKED = "private_space_hide_when_locked"

    private val listening = AtomicBoolean(false)
    private val diacritics = "\\p{M}+".toRegex()

    /** Whether the private space must disappear from the drawer while it's locked. */
    @JvmStatic
    fun isHiddenWhenLocked(context: Context): Boolean {
        listenForChanges(context)
        return systemHiddenWhenLocked(context) ?: prefs(context).getBoolean(PREF_HIDE_WHEN_LOCKED, false)
    }

    /** The system option, or null when the system doesn't give it to the launcher. */
    fun systemHiddenWhenLocked(context: Context): Boolean? {
        if (Build.VERSION.SDK_INT < 36) return null
        return try {
            val config = privateUserInfo(context)?.userConfig ?: return null
            if (config.containsKey(KEY_ENTRYPOINT_HIDDEN)) config.getBoolean(KEY_ENTRYPOINT_HIDDEN) else null
        } catch (t: Throwable) {
            Log.w(TAG, "Can't read the private space option", t)
            null
        }
    }

    /** Illune's own option is only needed when there is a private space and the system option can't be read. */
    fun needsIlluneOption(context: Context): Boolean =
        privateUser(context) != null && systemHiddenWhenLocked(context) == null

    fun illuneOption(context: Context): Boolean = prefs(context).getBoolean(PREF_HIDE_WHEN_LOCKED, false)

    fun setIlluneOption(context: Context, hide: Boolean) {
        prefs(context).edit().putBoolean(PREF_HIDE_WHEN_LOCKED, hide).apply()
        reload(context)
    }

    /** The private profile, or null when there is none. */
    fun privateUser(context: Context): UserHandle? {
        if (Build.VERSION.SDK_INT < 35) return null
        return try {
            val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return null
            context.getSystemService(UserManager::class.java)?.userProfiles?.firstOrNull { user ->
                launcherApps.getLauncherUserInfo(user)?.userType == UserManager.USER_TYPE_PROFILE_PRIVATE
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Can't find the private space", t)
            null
        }
    }

    fun isLocked(context: Context, user: UserHandle): Boolean = try {
        context.getSystemService(UserManager::class.java)?.isQuietModeEnabled(user) == true
    } catch (t: Throwable) {
        false
    }

    /** Asks the system to unlock the private space: it shows its own lock screen first. */
    fun unlock(context: Context) {
        val app = context.applicationContext
        Thread {
            try {
                val user = privateUser(app) ?: return@Thread
                app.getSystemService(UserManager::class.java)?.requestQuietModeEnabled(false, user)
            } catch (t: Throwable) {
                Log.w(TAG, "Can't unlock the private space", t)
            }
        }.start()
    }

    /** Title of the search result, also used to match what is typed. */
    fun searchTitle(context: Context): String = context.getString(R.string.illune_private_space_search_title)

    /** Whether a search must offer the private space: it's hidden and locked, and the query names it. */
    fun matchesSearch(context: Context, query: String): Boolean {
        val typed = normalize(query)
        if (typed.length < 3) return false
        val named = listOf(searchTitle(context), "private space").any { title ->
            val words = normalize(title)
            words.startsWith(typed) || words.split(' ').any { it.startsWith(typed) }
        }
        if (!named) return false
        val user = privateUser(context) ?: return false
        return isLocked(context, user) && isHiddenWhenLocked(context)
    }

    private fun normalize(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFKD).replace(diacritics, "")
            .lowercase(Locale.getDefault()).trim()

    @RequiresApi(35)
    private fun privateUserInfo(context: Context): LauncherUserInfo? {
        val user = privateUser(context) ?: return null
        return context.getSystemService(LauncherApps::class.java)?.getLauncherUserInfo(user)
    }

    /** Reloads the drawer when the system option changes, like the launcher of the system does. */
    private fun listenForChanges(context: Context) {
        if (Build.VERSION.SDK_INT < 36 || !listening.compareAndSet(false, true)) return
        val app = context.applicationContext
        try {
            app.getSystemService(LauncherApps::class.java)
                ?.registerCallback(ConfigCallback(app), Handler(Looper.getMainLooper()))
        } catch (t: Throwable) {
            Log.w(TAG, "Can't follow the private space option", t)
        }
    }

    private fun reload(context: Context) {
        try {
            LauncherAppState.getInstance(context.applicationContext).model.forceReload()
        } catch (t: Throwable) {
            Log.w(TAG, "Can't reload the launcher", t)
        }
    }

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @RequiresApi(36)
    private class ConfigCallback(private val context: Context) : LauncherApps.Callback() {
        override fun onUserConfigChanged(launcherUserInfo: LauncherUserInfo) {
            if (launcherUserInfo.userType == UserManager.USER_TYPE_PROFILE_PRIVATE) {
                IllunePrivateSpace.reload(context)
            }
        }

        override fun onPackageRemoved(packageName: String, user: UserHandle) = Unit

        override fun onPackageAdded(packageName: String, user: UserHandle) = Unit

        override fun onPackageChanged(packageName: String, user: UserHandle) = Unit

        override fun onPackagesAvailable(
            vararg packageNames: String,
            user: UserHandle,
            replacing: Boolean,
        ) = Unit

        override fun onPackagesUnavailable(
            packageNames: Array<String>,
            user: UserHandle,
            replacing: Boolean,
        ) = Unit
    }
}
