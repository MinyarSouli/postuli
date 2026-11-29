package com.postuli.app.ui.offre_detail.ui_elements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.postuli.app.domain.models.EstimationChances
import com.postuli.app.domain.models.Jugement
import com.postuli.app.domain.models.ResultatScore
import com.postuli.app.domain.models.ResultatVerification
import com.postuli.app.domain.models.StatutEligibilite
import com.postuli.app.domain.models.VerificationCondition
import com.postuli.app.domain.models.enFrancais
import com.postuli.app.ui.offre_list.ui_elements.BadgeChances
import com.postuli.app.ui.offre_list.ui_elements.BadgeEligibilite
import com.postuli.app.ui.offre_list.ui_elements.BadgeScore

/**
 * Section « Mon éligibilité » du détail : verdict du juge (BF12), chaque condition vérifiée avec sa raison,
 * pièces manquantes, score avec son calcul (BF13) et chances (BF14). L'affichage ne calcule rien :
 * tout vient des use cases du juge.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JugementOffre(jugement: Jugement) {
    val eligibilite = jugement.eligibilite
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            BadgeEligibilite(eligibilite.statut)
            jugement.valeurScore?.let { BadgeScore(it) }
            (jugement.chances as? EstimationChances.Estimee)?.let { BadgeChances(it.niveau) }
        }
        TexteCourant(
            when (eligibilite.statut) {
                StatutEligibilite.ELIGIBLE -> "Tu remplis toutes les conditions et ton dossier contient toutes les pièces demandées."
                StatutEligibilite.NON_ELIGIBLE -> "Tu ne remplis pas au moins une condition (en rouge ci-dessous)."
                StatutEligibilite.A_COMPLETER -> "Complète ton dossier pour que l'app puisse vérifier toutes les conditions."
                StatutEligibilite.PIECES_MANQUANTES ->
                    "Tu remplis les conditions, mais il manque : ${eligibilite.piecesManquantes.joinToString(", ") { it.libelle }}."
            }
        )

        if (eligibilite.verifications.isEmpty()) {
            TexteDiscret("Aucune condition particulière publiée.")
        } else {
            eligibilite.verifications.forEach { LigneVerification(it) }
        }

        HorizontalDivider()
        when (val score = jugement.score) {
            is ResultatScore.Calcule -> {
                TexteCourant("Score estimé : ${enFrancais(score.valeur)}", gras = true)
                TexteDiscret(score.detail)
            }
            is ResultatScore.Indisponible -> {
                TexteCourant("Score indisponible", gras = true)
                TexteDiscret(score.raison)
            }
        }
        when (val chances = jugement.chances) {
            is EstimationChances.Estimee -> TexteDiscret(
                "Seuil de l'année précédente : ${enFrancais(chances.seuil)}. " +
                    "Fortes à partir de ${enFrancais(chances.seuil + 1)}, faibles en dessous de ${enFrancais(chances.seuil - 1)}."
            )
            is EstimationChances.Indisponible -> TexteCourant(chances.raison)
        }
        TexteDiscret(
            "Estimation indicative, calculée sur ton téléphone avec la formule publiée par l'établissement : " +
                "seule sa décision compte."
        )
    }
}

@Composable
private fun LigneVerification(verification: VerificationCondition) {
    val (icone, couleur) = when (verification.resultat) {
        ResultatVerification.REMPLIE -> Icons.Outlined.CheckCircle to MaterialTheme.colorScheme.primary
        ResultatVerification.NON_REMPLIE -> Icons.Outlined.Cancel to MaterialTheme.colorScheme.error
        ResultatVerification.INCONNUE -> Icons.AutoMirrored.Outlined.HelpOutline to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row {
        Icon(icone, contentDescription = null, tint = couleur, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(verification.condition, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(2.dp))
            Text(verification.explication, style = MaterialTheme.typography.bodySmall, color = couleur)
        }
    }
}

@Composable
private fun TexteCourant(texte: String, gras: Boolean = false) {
    Text(
        text = texte,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = if (gras) FontWeight.SemiBold else null,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun TexteDiscret(texte: String) {
    Text(text = texte, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
