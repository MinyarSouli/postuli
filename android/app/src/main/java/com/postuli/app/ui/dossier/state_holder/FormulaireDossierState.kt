package com.postuli.app.ui.dossier.state_holder

import com.postuli.app.domain.models.ChampDossier
import com.postuli.app.domain.models.MoyennesReleve
import com.postuli.app.domain.models.TypeOffre
import java.time.LocalDate

/**
 * Saisie en cours dans les écrans Informations personnelles, Parcours et Préférences.
 * Les champs sont gardés en texte (comme ils sont tapés) : la conversion en nombres se fait à l'enregistrement.
 */
data class FormulaireDossierState(
    /** Texte de chaque champ (sauf la date de naissance, choisie dans un calendrier). Mention et session : leur code. */
    val valeurs: Map<ChampDossier, String> = emptyMap(),
    val dateNaissance: LocalDate? = null,
    val domaines: List<String> = emptyList(),
    val typesSouhaites: Set<TypeOffre> = emptySet(),
    val villes: List<String> = emptyList(),
    /** Propositions tirées des offres en cache (domaines et villes déjà vus). */
    val domainesSuggeres: List<String> = emptyList(),
    val villesSuggerees: List<String> = emptyList(),
    /** Erreur affichée sous chaque champ. */
    val erreurs: Map<ChampDossier, String> = emptyMap(),
    /** Vrai quand le dossier du cache a été chargé dans le formulaire. */
    val estCharge: Boolean = false,
    /** Enregistrement en cours. */
    val isLoading: Boolean = false,
    val error: String = "",
    /** Passe à true après l'enregistrement : l'écran revient alors au dossier. */
    val estEnregistre: Boolean = false,
    /** Scan d'un relevé en cours (lecture du texte sur le téléphone, phase 19). */
    val scanEnCours: Boolean = false,
    /** Moyennes trouvées par le scan, en attente de vérification ; null = pas d'écran de vérification. */
    val moyennesScannees: MoyennesReleve? = null,
    /** Message si le scan n'a rien trouvé ou n'a pas pu lire l'image ; vide sinon. */
    val erreurScan: String = "",
    /** Faux quand le téléphone n'a aucun réseau (bandeau « Hors ligne : enregistré sur le téléphone »). */
    val reseauDisponible: Boolean = true
)
