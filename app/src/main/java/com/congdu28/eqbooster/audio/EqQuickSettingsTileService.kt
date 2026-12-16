package com.congdu28.eqbooster.audio

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.congdu28.eqbooster.R
import com.congdu28.eqbooster.data.EqRepository
import com.congdu28.eqbooster.model.AudioBrandTuningsCatalog

class EqQuickSettingsTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val repo = EqRepository.getInstance(this)
        val nextEnabled = !repo.settings.value.isMasterEnabled
        repo.setMasterEnabled(nextEnabled)

        if (nextEnabled) {
            EqForegroundService.startOrUpdate(this)
        } else {
            EqForegroundService.stopService(this)
        }
        refreshTile()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val settings = EqRepository.getInstance(this).settings.value
        val activeProfile = settings.currentProfile()
        val brandTuning = AudioBrandTuningsCatalog.findById(activeProfile.audioBrandTuningId)

        tile.state = if (settings.isMasterEnabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.qs_tile_label)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (settings.isMasterEnabled) brandTuning.brandName else "Đang tắt"
        }
        runCatching { tile.updateTile() }
    }

    companion object {
        fun requestSync(context: Context) {
            runCatching {
                requestListeningState(
                    context,
                    ComponentName(context, EqQuickSettingsTileService::class.java)
                )
            }
        }

        fun requestAddTile(context: Context, onResult: (String) -> Unit) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val statusBarManager = context.getSystemService(StatusBarManager::class.java)
                if (statusBarManager == null) {
                    onResult("Không truy cập được thanh trạng thái. Hãy kéo thanh thông báo xuống và bấm Chỉnh sửa (Edit) để thêm EQ Booster.")
                    return
                }
                statusBarManager.requestAddTileService(
                    ComponentName(context, EqQuickSettingsTileService::class.java),
                    context.getString(R.string.qs_tile_label),
                    Icon.createWithResource(context, R.drawable.ic_notification_eq),
                    context.mainExecutor
                ) { code ->
                    val message = when (code) {
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                            "Đã thêm phím tắt EQ Booster lên thanh thông báo!"
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                            "Phím tắt EQ Booster đã có sẵn trên thanh thông báo của bạn."
                        else ->
                            "Bạn có thể kéo thanh thông báo xuống, bấm nút Sửa (bút chì) và kéo EQ Booster lên."
                    }
                    onResult(message)
                }
            } else {
                onResult("Kéo thanh thông báo xuống 2 lần → bấm biểu tượng Sửa (Edit/Bút chì) → kéo phím tắt \"EQ Booster\" lên bảng điều khiển nhanh.")
            }
        }
    }
}
