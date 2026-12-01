package com.postuli.app.ui.profil.state_holder

import com.postuli.app.domain.models.Etudiant

/** Tout ce que l'écran Profil affiche. */
data class ProfilState(
    val etudiant: Etudiant? = null,
    val isLoading: Boolean = false,
    val error: String = "",
    /** Vrai si le dossier ou les candidatures ont des modifications pas encore envoyées ou refusées (perdues à la déconnexion). */
    val modificationsEnAttente: Boolean = false,
    /** « Vérifier maintenant » (correctif 03) : vérification des nouvelles offres en cours. */
    val verificationEnCours: Boolean = false,
    /** Résultat de la dernière vérification, ex. « 2 nouvelles offres signalées. » ou « Hors ligne ». */
    val messageVerification: String = "",
    /** Notifications affichables sur ce téléphone (correctif 07) ; null tant que ce n'est pas vérifié. */
    val notificationsAutorisees: Boolean? = null,
    /** Domaines des préférences du dossier (sans domaine : aucune nouvelle offre notifiée) ; null sans dossier. */
    val domainesSuivis: List<String>? = null,
    /** Passe à true après la déconnexion : l'écran revient alors à la connexion. */
    val estDeconnecte: Boolean = false
)
