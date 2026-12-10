package id.ridhozahrann.nextdns.tile

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import id.ridhozahrann.nextdns.MainActivity
import id.ridhozahrann.nextdns.core.storage.SharedPreferencesStore
import id.ridhozahrann.nextdns.core.util.AndroidConnectivityPrivateDnsInspector

/**
 * Android Quick Settings tile showing live Private DNS status for NextDNS
 * and launching the app on tap.
 */
class NextDnsTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun updateTileState() {
        val tile = qsTile ?: return
        val prefs = SharedPreferencesStore(applicationContext)
        val isEnglish = prefs.appLanguage.isEnglish()
        val status = AndroidConnectivityPrivateDnsInspector(applicationContext).inspect()

        val isNextDnsActive = status.isNextDnsHostname
        tile.state = if (isNextDnsActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "NextDNS"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (isNextDnsActive) {
                status.extractedProfileId ?: status.normalizedHostname
            } else {
                if (isEnglish) "Not active" else "Belum aktif"
            }
        }
        tile.updateTile()
    }
}
