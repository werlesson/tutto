package com.ultratv.tv.nativeapp.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.ultratv.tv.nativeapp.data.remote.PhoneBackupRouter
import com.ultratv.tv.nativeapp.i18n.DesignStrings
import com.ultratv.tv.nativeapp.i18n.tuttoBackupNew
import com.ultratv.tv.nativeapp.i18n.tuttoBackupOpen
import com.ultratv.tv.nativeapp.i18n.tuttoBackupPass
import com.ultratv.tv.nativeapp.i18n.tuttoBackupShort
import com.ultratv.tv.nativeapp.ui.design.Icons

/** Senha do arquivo de backup no app do celular: [creating] exige o tamanho mínimo; para abrir, vale a que o arquivo tiver. */
@Composable
fun BackupPasswordDialog(D: DesignStrings, creating: Boolean, onDismiss: () -> Unit, onPassword: (String) -> Unit) {
    var pass by remember { mutableStateOf("") }
    val min = if (creating) PhoneBackupRouter.MIN_PASSWORD else 1
    AddProviderDialog(
        title = if (creating) D.exportBackup else D.importBackup, subtitle = if (creating) D.tuttoBackupNew else D.tuttoBackupOpen, icon = Icons.File,
        onDismiss = onDismiss, onSubmit = { onPassword(pass) }, canSubmit = pass.length >= min, submitLabel = if (creating) D.exportBackup else D.importBackup,
    ) {
        FormField(
            D.tuttoBackupPass, pass, { pass = it.take(200) }, password = true, autoFocus = true, last = true, required = true,
            error = if (pass.isNotEmpty() && pass.length < min) D.tuttoBackupShort else null, testTag = "field-backup-pass",
        )
    }
}
