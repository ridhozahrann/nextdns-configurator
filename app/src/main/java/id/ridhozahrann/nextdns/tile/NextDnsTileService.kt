package id.ridhozahrann.nextdns.tile

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import id.ridhozahrann.nextdns.MainActivity
import id.ridhozahrann.nextdns.core.i18n.AppStrings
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
        val strings = AppStrings.En
        val prefs = SharedPreferencesStore(applicationContext)
        val expectedProfileId = prefs.activeProfileId?.trim()?.takeIf { it.isNotEmpty() }
        val expectedProfileName = prefs.activeProfileName?.trim()?.takeIf { it.isNotEmpty() }

        val isNextDnsActive = status.isNextDnsHostname
        val isReversed = isNextDnsActive && status.isLikelyReversedFormat(expectedProfileId)
        tile.state = if (isNextDnsActive && !isReversed) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "NextDNS"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                isReversed ->
                    strings.deviceStatusReversedHostname
                isNextDnsActive && status.isDifferentNextDnsProfile(expectedProfileId) ->
                    strings.deviceStatusDifferentProfile
                isNextDnsActive && expectedProfileId == null ->
                    status.extractedDeviceLabel ?: strings.tileStatusActive
                isNextDnsActive && status.matchesProfile(expectedProfileId) ->
                    expectedProfileName ?: strings.deviceStatusVerified
                isNextDnsActive -> strings.tileStatusActive
                status.isOff -> strings.deviceStatusPrivateDnsOff
                status.isOpportunisticMode -> strings.androidPrivateDnsAutoMode
                else -> strings.tileStatusNotActive
            }
        }
        tile.updateTile()
    }

    companion object {
        const val EXTRA_OPEN_TROUBLESHOOTER = "id.ridhozahrann.nextdns.extra.OPEN_TROUBLESHOOTER"

        fun requestRefresh(context: Context) {
            runCatching {
                val component = ComponentName(context, NextDnsTileService::class.java)
                TileService.requestListeningState(context.applicationContext, component)
            }
        }
    }
}
