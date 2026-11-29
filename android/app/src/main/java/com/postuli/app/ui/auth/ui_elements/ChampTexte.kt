package com.postuli.app.ui.auth.ui_elements

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType

/** Champ de saisie d'une ligne avec une icône et son message d'erreur en dessous. */
@Composable
fun ChampTexte(
    valeur: String,
    onValeurChange: (String) -> Unit,
    label: String,
    icone: ImageVector,
    erreur: String?,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalisation: KeyboardCapitalization = KeyboardCapitalization.None,
    imeAction: ImeAction = ImeAction.Next,
    enabled: Boolean = true
) {
    OutlinedTextField(
        value = valeur,
        onValueChange = onValeurChange,
        label = { Text(label) },
        leadingIcon = { Icon(icone, contentDescription = null) },
        isError = erreur != null,
        supportingText = erreur?.let { { Text(it) } },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            capitalization = capitalisation,
            imeAction = imeAction
        ),
        modifier = modifier.fillMaxWidth()
    )
}
