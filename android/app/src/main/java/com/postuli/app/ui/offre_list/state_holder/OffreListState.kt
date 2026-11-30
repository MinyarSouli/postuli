package com.postuli.app.ui.offre_list.state_holder

import com.postuli.app.domain.models.FiltresOffres
import com.postuli.app.domain.models.OffreJugee
import java.time.Instant

/** Tout ce que la liste des offres affiche (comme CoinListState dans Crypto, plus les filtres et le cache). */
data class OffreListState(
    /** Offres filtrées, chacune avec le verdict du juge (éligibilité, score, chances). */
    val offres: List<OffreJugee> = emptyList(),
    /** Mise à jour depuis le serveur en cours (roue du tirage vers le bas, ou loader si le cache est vide). */
    val isLoading: Boolean = false,
    /** Message de la dernière mise à jour ratée ; vide si elle a réussi. */
    val error: String = "",
    val filtres: FiltresOffres = FiltresOffres(),
    /** Choix proposés dans les menus Domaine et Ville : valeurs présentes dans tout le cache. */
    val domainesDisponibles: List<String> = emptyList(),
    val villesDisponibles: List<String> = emptyList(),
    /** Dernière mise à jour réussie du cache ; null = rien n'a encore été téléchargé. */
    val misAJourLe: Instant? = null,
    /** Vrai dès que Room a répondu une première fois (évite d'afficher « aucune offre » avant la lecture). */
    val cacheLu: Boolean = false,
    /** Candidature groupée (BF17) : domaine → offres où postuler (conditions remplies, ouvertes, pas encore postulées). */
    val candidatureGroupee: Map<String, List<OffreJugee>> = emptyMap(),
    /** Résultat de la dernière candidature groupée ; vide sinon. */
    val messageGroupe: String = "",
    /** Faux quand le téléphone n'a aucun réseau (bandeau « Hors ligne »). */
    val reseauDisponible: Boolean = true
)
