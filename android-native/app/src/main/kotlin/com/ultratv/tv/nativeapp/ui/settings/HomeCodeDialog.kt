package com.ultratv.tv.nativeapp.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.ultratv.tv.nativeapp.i18n.DesignStrings
import com.ultratv.tv.nativeapp.i18n.tuttoCode
import com.ultratv.tv.nativeapp.i18n.tuttoCodeSub
import com.ultratv.tv.nativeapp.i18n.tuttoCodeSave
import com.ultratv.tv.nativeapp.ui.design.Icons

/** Código da casa: visível enquanto se digita (é difícil acertar às cegas no controle), nunca mostrado depois de salvo. */
@Composable
fun HomeCodeDialog(D: DesignStrings, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var code by remember { mutableStateOf("") }
    AddProviderDialog(
        title = D.tuttoCode, subtitle = D.tuttoCodeSub, icon = Icons.Monitor, onDismiss = onDismiss,
        onSubmit = { onSave(code.trim()) }, canSubmit = code.isNotBlank(), submitLabel = D.tuttoCodeSave,
    ) { FormField(D.tuttoCode, code, { code = it.take(64) }, autoFocus = true, last = true, required = true, testTag = "field-homecode") }
}
