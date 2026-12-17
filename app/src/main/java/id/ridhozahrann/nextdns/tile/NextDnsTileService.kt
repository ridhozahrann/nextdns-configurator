package id.ridhozahrann.nextdns.tile

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import id.ridhozahrann.nextdns.MainActivity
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
            putExtra(EXTRA_OPEN_TROUBLESHOOTER, true)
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
        val status = AndroidConnectivityPrivateDnsInspector(applicationContext).inspect()

        val isNextDnsActive = status.isNextDnsHostname
        tile.state = if (isNextDnsActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "NextDNS"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (isNextDnsActive) {
                status.extractedProfileId ?: status.normalizedHostname
            } else {
                "Not active"
            }
        }
        tile.updateTile()
    }

    companion object {
        const val EXTRA_OPEN_TROUBLESHOOTER = "id.ridhozahrann.nextdns.extra.OPEN_TROUBLESHOOTER"
    }
}
