package com.postuli.app.ui.autofill.state_holder

import com.postuli.app.domain.models.Candidature
import com.postuli.app.domain.models.FormulairePret

/** Tout ce que l'écran de remplissage affiche. */
data class AutofillState(
    /** Formulaire à ouvrir et valeurs à y mettre ; null pendant le chargement ou en cas d'erreur. */
    val formulaire: FormulairePret? = null,
    val isLoading: Boolean = false,
    val error: String = "",
    /** Candidature à cette offre (pour « J'ai envoyé » et l'envoi automatique). */
    val candidature: Candidature? = null,
    /** Nombre de champs de la page remplis par le script (null tant que la page n'est pas chargée). */
    val champsRemplis: Int? = null,
    val envoiEnCours: Boolean = false,
    /** Message après une action (envoi automatique refusé, déclaration...) ; vide sinon. */
    val message: String = "",
    /** Passe à true après l'envoi automatique ou la déclaration : l'écran se ferme. */
    val termine: Boolean = false,
    /** Numéro de dossier lu sur la page de confirmation du site après l'envoi (correctif 07) ; null sinon. */
    val numeroDossierLu: String? = null,
    /** Faux quand le téléphone n'a aucun réseau (bandeau « Hors ligne »). */
    val reseauDisponible: Boolean = true
)
