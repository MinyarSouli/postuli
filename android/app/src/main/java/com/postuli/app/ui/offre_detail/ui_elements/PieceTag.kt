package com.postuli.app.ui.offre_detail.ui_elements

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Puce d'une pièce demandée par l'offre (comme CoinTag dans Crypto). */
@Composable
fun PieceTag(
    typeDocument: String
) {
    Box(
        modifier = Modifier
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(100.dp)
            )
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = libellePiece(typeDocument),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

/** Libellé lisible d'un type de document reçu de l'API. */
private fun libellePiece(typeDocument: String): String = when (typeDocument) {
    "CIN" -> "CIN"
    "RELEVE_L1" -> "Relevé de notes L1"
    "RELEVE_L2" -> "Relevé de notes L2"
    "RELEVE_L3" -> "Relevé de notes L3"
    "DIPLOME" -> "Diplôme ou attestation"
    "CV" -> "CV"
    "PHOTO" -> "Photo"
    "LETTRE" -> "Lettre de motivation"
    else -> typeDocument
}
