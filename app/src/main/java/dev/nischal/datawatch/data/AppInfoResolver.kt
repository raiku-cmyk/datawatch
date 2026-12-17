package dev.nischal.datawatch.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Process
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

enum class AppKind { APP, TETHER, REMOVED, SYSTEM }

data class AppIdentity(val label: String, val packages: List<String>, val pkg: String?, val kind: AppKind)

/**
 * Maps the UIDs reported by NetworkStats to something a human can read.
 *  - shared UIDs: one identity, all packages listed once (the UID's bytes are counted once)
 *  - tethering: kernel accounting bucket UID -5 -> "Hotspot & tethering"
 *  - system UIDs (below the first app UID): grouped into one "Android system" row
 *  - uninstalled apps / removed UIDs: grouped into one "Uninstalled apps" row
 *  - other users / work profile: grouped into one "Other user / work profile" row
 */
class AppInfoResolver(private val context: Context) {
    private val pm: PackageManager = context.packageManager
    private val icons = LruCache<Int, ImageBitmap>(96)
    private val identities = HashMap<Int, AppIdentity>()
    // UserHandle#getUserId is not in the public SDK; Android assigns UIDs in blocks of 100000
    // per user (user 0 apps: 10000-19999, work profile / user 10: 1010000+).
    private val myUserId = Process.myUid() / PER_USER_RANGE

    @Synchronized
    fun resolve(uid: Int): AppIdentity {
        identities[uid]?.let { return it }
        val id = when {
            uid == UID_TETHERING -> AppIdentity("Hotspot & tethering", emptyList(), null, AppKind.TETHER)
            uid == UID_REMOVED -> AppIdentity("Uninstalled apps", emptyList(), null, AppKind.REMOVED)
            uid in 0 until Process.FIRST_APPLICATION_UID ->
                AppIdentity("Android system", emptyList(), null, AppKind.SYSTEM)
            uid >= Process.FIRST_APPLICATION_UID && uid / PER_USER_RANGE != myUserId ->
                AppIdentity(LABEL_OTHER_USER, emptyList(), null, AppKind.SYSTEM)
            else -> {
                val pkgs: List<String> = try {
                    pm.getPackagesForUid(uid)?.toList() ?: emptyList()
                } catch (t: Throwable) {
                    emptyList()
                }
                if (pkgs.isEmpty()) {
                    AppIdentity("Uninstalled apps", emptyList(), null, AppKind.REMOVED)
                } else {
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
        private const val PER_USER_RANGE = 100_000
        const val UID_TETHERING = -5
        const val UID_REMOVED = -4

        /** Synthetic UIDs used to merge rows that share an identity. */
        const val UID_SYSTEM_GROUP = -6
        const val UID_OTHER_USER_GROUP = -7
        const val LABEL_OTHER_USER = "Other user / work profile"
    }
}
