package com.postuli.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.postuli.app.domain.models.NiveauChances
import com.postuli.app.domain.models.StatutCandidature
import com.postuli.app.domain.models.StatutEligibilite
import com.postuli.app.domain.models.StatutOffre
import com.postuli.app.domain.models.enFrancais
import com.postuli.app.domain.models.joursAvantLimite
import com.postuli.app.ui.theme.PostuliCouleurs
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Badges et format des dates partagés par plusieurs écrans (offres, détail, candidatures, dossier) :
 * statut et échéance d'une offre, verdict du juge, statut d'une candidature.
 */

private val FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/** Date affichée à la française : 15/07/2026. */
fun LocalDate.enFrancais(): String = format(FORMAT_DATE)

/** Petite étiquette colorée aux coins arrondis. */
@Composable
fun Badge(
    texte: String,
    couleurFond: Color,
    couleurTexte: Color,
    modifier: Modifier = Modifier
) {
    Text(
        text = texte,
        style = MaterialTheme.typography.labelMedium,
        color = couleurTexte,
        modifier = modifier
            .background(couleurFond, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

/** Badge du statut : Ouverte (bleu) ou Fermée (gris). */
@Composable
fun BadgeStatut(statut: StatutOffre?) {
    when (statut) {
        StatutOffre.OUVERTE -> Badge(
            texte = statut.libelle,
            couleurFond = MaterialTheme.colorScheme.primaryContainer,
            couleurTexte = MaterialTheme.colorScheme.onPrimaryContainer
        )
        StatutOffre.FERMEE, StatutOffre.A_VALIDER -> Badge(
            texte = statut.libelle,
            couleurFond = MaterialTheme.colorScheme.surfaceVariant,
            couleurTexte = MaterialTheme.colorScheme.onSurfaceVariant
        )
        null -> Unit
    }
}

/**
 * Badge ambre quand la date limite approche (7 jours ou moins), rouge pâle quand elle est dépassée.
 * Rien n'est affiché s'il reste plus d'une semaine ou s'il n'y a pas de date limite.
 */
@Composable
fun BadgeEcheance(dateLimite: LocalDate?) {
    val jours = joursAvantLimite(dateLimite) ?: return
    when {
        jours < 0 -> Badge(
            texte = "Date limite dépassée",
            couleurFond = MaterialTheme.colorScheme.errorContainer,
            couleurTexte = MaterialTheme.colorScheme.onErrorContainer
        )
        jours <= 7 -> Badge(
            texte = when (jours) {
                0L -> "Clôture aujourd'hui"
                1L -> "Clôture demain"
                else -> "Clôture dans $jours j"
            },
            couleurFond = MaterialTheme.colorScheme.tertiaryContainer,
            couleurTexte = MaterialTheme.colorScheme.onTertiaryContainer
        )
    }
}

/** Badge du juge (BF12) : Éligible (vert), Pièces manquantes (ambre), À compléter (gris), Non éligible (rouge). */
@Composable
fun BadgeEligibilite(statut: StatutEligibilite) {
    val (fond, texte) = when (statut) {
        StatutEligibilite.ELIGIBLE -> PostuliCouleurs.succes.conteneur to PostuliCouleurs.succes.surConteneur
        StatutEligibilite.PIECES_MANQUANTES ->
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        StatutEligibilite.A_COMPLETER -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        StatutEligibilite.NON_ELIGIBLE -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
    Badge(texte = statut.libelle, couleurFond = fond, couleurTexte = texte)
}

/** Badge des chances (BF14) : fortes (vert), moyennes (ambre), faibles (rouge). */
@Composable
fun BadgeChances(niveau: NiveauChances) {
    val (fond, texte) = when (niveau) {
        NiveauChances.FORTES -> PostuliCouleurs.succes.conteneur to PostuliCouleurs.succes.surConteneur
        NiveauChances.MOYENNES -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        NiveauChances.FAIBLES -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
    Badge(texte = niveau.libelle, couleurFond = fond, couleurTexte = texte)
}

/** Badge neutre du score, ex. « Score 13,25 ». */
@Composable
fun BadgeScore(valeur: Double) {
    Badge(
        texte = "Score ${enFrancais(valeur)}",
        couleurFond = MaterialTheme.colorScheme.primaryContainer,
        couleurTexte = MaterialTheme.colorScheme.onPrimaryContainer
    )
}

/** Badge coloré du statut d'une candidature (BF18). */
@Composable
fun BadgeStatutCandidature(statut: StatutCandidature) {
    val (fond, texte) = when (statut) {
        StatutCandidature.A_ENVOYER -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        StatutCandidature.ENVOYEE_CONFIRMEE, StatutCandidature.ENVOYEE_DECLAREE, StatutCandidature.EN_ETUDE ->
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        StatutCandidature.LISTE_ATTENTE -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        StatutCandidature.ACCEPTEE -> PostuliCouleurs.succes.conteneur to PostuliCouleurs.succes.surConteneur
        StatutCandidature.REFUSEE -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
    Badge(texte = statut.libelle, couleurFond = fond, couleurTexte = texte)
}
