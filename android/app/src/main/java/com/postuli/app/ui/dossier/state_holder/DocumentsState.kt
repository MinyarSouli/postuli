package com.postuli.app.ui.dossier.state_holder

import com.postuli.app.domain.models.Document
import com.postuli.app.domain.models.TypeDocument

/** Tout ce que l'écran des pièces du dossier affiche. */
data class DocumentsState(
    /** Pièce présente pour chaque type (absente = pas dans la carte). */
    val documents: Map<TypeDocument, Document> = emptyMap(),
    /** Faux tant que le dossier n'a jamais été téléchargé : on ne peut pas encore ajouter de pièce. */
    val dossierDisponible: Boolean = false,
    val cacheLu: Boolean = false,
    /** Pièce en cours de copie ou de suppression (roue sur sa carte). */
    val typeEnCours: TypeDocument? = null,
    /** Message du dernier ajout refusé (format, taille...) ; vide sinon. */
    val error: String = "",
    /** Faux quand le téléphone n'a aucun réseau (bandeau « Hors ligne »). */
    val reseauDisponible: Boolean = true
)
