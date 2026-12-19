package com.example.banglakeyboard.utils

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
import com.example.banglakeyboard.ime.BengaliInputMethodService

data class ImeSystemStatus(
    val isEnabled: Boolean = false,
    val isSelected: Boolean = false,
    val hasMicPermission: Boolean = false
)

object ImeStatusHelper {

    fun queryStatus(context: Context): ImeSystemStatus {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val expectedServiceClass = BengaliInputMethodService::class.java.name
        val pkgName = context.packageName

        val enabled = imm?.enabledInputMethodList?.any {
            it.packageName == pkgName && it.serviceName == expectedServiceClass
        } == true

        val defaultIme = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.DEFAULT_INPUT_METHOD
        ).orEmpty()
        val selected = defaultIme.startsWith("$pkgName/") && defaultIme.contains("BengaliInputMethodService")

        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        return ImeSystemStatus(
            isEnabled = enabled,
            isSelected = selected,
            hasMicPermission = hasMic
        )
    }

    fun openInputMethodSettings(context: Context) {
        val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun showInputMethodPicker(context: Context) {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }
}
