package dev.nischal.datawatch.data

import android.content.Context
import android.content.pm.PackageManager
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

enum class AppKind { APP, TETHER, REMOVED, SYSTEM }

data class AppIdentity(val label: String, val packages: List<String>, val pkg: String?, val kind: AppKind)

/**
 * Maps the UIDs reported by NetworkStats to something a human can read.
 *  - shared UIDs: one identity, all packages listed once (the UID's bytes are counted once)
 *  - uninstalled apps: getPackagesForUid returns nothing -> "Uninstalled apps"
 *  - tethering: kernel accounting bucket UID -5 -> "Hotspot & tethering"
 */
class AppInfoResolver(private val context: Context) {
    private val pm: PackageManager = context.packageManager
    private val icons = LruCache<Int, ImageBitmap>(96)
    private val identities = HashMap<Int, AppIdentity>()

    @Synchronized
    fun resolve(uid: Int): AppIdentity {
        identities[uid]?.let { return it }
        val pkgs: List<String> = try {
            pm.getPackagesForUid(uid)?.toList() ?: emptyList()
        } catch (t: Throwable) {
            emptyList()
        }
        val id = when {
            uid == UID_TETHERING -> AppIdentity("Hotspot & tethering", emptyList(), null, AppKind.TETHER)
            uid == 0 -> AppIdentity("Android system", emptyList(), null, AppKind.SYSTEM)
            pkgs.isEmpty() -> AppIdentity("Uninstalled apps", emptyList(), null, AppKind.REMOVED)
            else -> {
                val primary = pkgs.first()
                val label = try {
                    pm.getApplicationInfo(primary, 0).loadLabel(pm).toString()
                } catch (t: Throwable) {
                    primary
                }
                val name = if (pkgs.size > 1) "$label +${pkgs.size - 1}" else label
                AppIdentity(name, pkgs, primary, AppKind.APP)
            }
        }
        identities[uid] = id
        return id
    }

    fun icon(uid: Int, pkg: String?): ImageBitmap? {
        icons.get(uid)?.let { return it }
        if (pkg == null) return null
        return try {
            val d = pm.getApplicationIcon(pkg)
            val bmp = d.toBitmap(108, 108).asImageBitmap()
            icons.put(uid, bmp)
            bmp
        } catch (t: Throwable) {
            null
        }
    }

    companion object {
        const val UID_TETHERING = -5
        const val UID_REMOVED = -4
    }
}
