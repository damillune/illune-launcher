package app.illune.icons

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.os.UserHandle
import app.lawnchair.icons.shape.IconShape
import app.lawnchair.icons.shape.PathShapeDelegate
import com.android.launcher3.LauncherAppState
import com.android.launcher3.graphics.ShapeDelegate
import com.android.launcher3.util.ComponentKey
import java.util.concurrent.ConcurrentHashMap

/**
 * Illune: an icon shape of its own for one app (home screen and app drawer). Apps without one
 * keep the shape chosen in the settings.
 */
object IlluneIconShapes {

    private const val PREFS = "illune_icon_shapes"

    /** Saved value of an app that follows the shape chosen in the settings. */
    const val DEFAULT = ""

    /** Saved value of the system shape. */
    const val SYSTEM = "system"

    private val shapes = ConcurrentHashMap<String, ShapeDelegate>()

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun key(componentKey: ComponentKey): String =
        "${componentKey.componentName.flattenToString()}#${componentKey.user.hashCode()}"

    /** The saved shape of this app: [DEFAULT], [SYSTEM] or a shape of [IconShape]. */
    fun get(context: Context, componentKey: ComponentKey): String =
        prefs(context).getString(key(componentKey), DEFAULT) ?: DEFAULT

    /** Saves the shape of this app and redraws its icon. Call it off the main thread. */
    fun set(context: Context, componentKey: ComponentKey, value: String) {
        val key = key(componentKey)
        prefs(context).edit().apply {
            if (value == DEFAULT) remove(key) else putString(key, value)
        }.apply()
        LauncherAppState.getInstance(context).model.onAppIconChanged(
            componentKey.componentName.packageName,
            componentKey.user,
        )
    }

    /** The shape to cut the icon of this app with, or null for the shape chosen in the settings. */
    @JvmStatic
    fun shapeFor(context: Context, componentKey: ComponentKey?): ShapeDelegate? {
        if (componentKey == null) return null
        val value = get(context, componentKey)
        if (value == DEFAULT) return null
        shapes[value]?.let { return it }
        val iconShape = IconShape.fromString(value, context) ?: return null
        return PathShapeDelegate(iconShape).also { shapes[value] = it }
    }

    /** Part of the icon cache state of a package: changes when the shape of one of its apps does. */
    @JvmStatic
    fun cacheState(context: Context, info: ApplicationInfo?): String {
        if (info == null) return ""
        val prefix = "${info.packageName}/"
        val suffix = "#${UserHandle.getUserHandleForUid(info.uid).hashCode()}"
        val state = prefs(context).all.entries
            .filter { it.key.startsWith(prefix) && it.key.endsWith(suffix) }
            .sortedBy { it.key }
            .joinToString(";") { "${it.key}=${it.value}" }
        return if (state.isEmpty()) "" else ",is=$state"
    }
}
