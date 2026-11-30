package com.postuli.app.data.repositories

import com.postuli.app.data.data_sources.local.entities.OffreEntity
import kotlinx.coroutines.flow.Flow

/**
 * Accès aux offres, offline-first (comme CoinRepository dans Crypto, section 4.4) :
 * la lecture vient TOUJOURS du cache Room ; le réseau sert seulement à remettre ce cache à jour.
 */
interface OffreRepository {
    /** Toutes les offres du cache ; réémis à chaque mise à jour de la table. */
    fun getOffres(): Flow<List<OffreEntity>>

    /** Heure (millisecondes) de la dernière mise à jour réussie de la liste, null si le cache est vide. */
    fun getDerniereMiseAJour(): Flow<Long?>

    /** Une offre du cache (null si elle n'y est pas). */
    fun getOffre(offreId: Long): Flow<OffreEntity?>

    /**
     * Télécharge la liste et remplace le cache, si le cache a plus de 6 h ou si [forcer] est vrai
     * (tirage vers le bas, « Réessayer ») ; puis, même si la liste est récente, les détails manquants ou trop vieux
     * (le juge en a besoin hors ligne).
     * Lance HttpException ou IOException si la liste elle-même échoue.
     */
    suspend fun rafraichirOffres(forcer: Boolean)

    /**
     * Vérification en arrière-plan des nouvelles offres : télécharge TOUJOURS la liste (sans attendre les 6 h du cache),
     * puis seulement les détails manquants ou trop vieux. Mêmes exceptions que [rafraichirOffres].
     */
    suspend fun verifierNouvellesOffres()

    /**
     * Offres du cache jamais signalées par la vérification des nouvelles offres ; elles sont marquées comme connues
     * (une offre n'est renvoyée qu'une fois). Premier appel de la session : liste vide (toutes deviennent connues).
     */
    suspend fun prendreOffresNonSignalees(): List<OffreEntity>

    /** Même principe pour le détail d'une offre (conditions, pièces, formule, seuil). */
    suspend fun rafraichirOffre(offreId: Long, forcer: Boolean)
}
