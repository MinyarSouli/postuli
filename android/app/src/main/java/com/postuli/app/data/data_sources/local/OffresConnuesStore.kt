package com.postuli.app.data.data_sources.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey

/**
 * Offres déjà vues par la vérification des nouvelles offres (correctif 03) : une offre n'est signalée qu'une fois,
 * même si elle est arrivée dans le cache par un autre chemin (tirage de la liste, passage au démarrage).
 * Rangées dans le même DataStore que la session : la déconnexion (TokenStore.effacer) les efface aussi.
 */
class OffresConnuesStore(private val dataStore: DataStore<Preferences>) {

    /**
     * Enregistre [ids] comme connues et renvoie celles qui ne l'étaient pas. Tout premier appel de la session :
     * tout est enregistré et rien n'est renvoyé (on ne signale pas toute la liste à la connexion).
     * Une seule écriture DataStore (atomique) : deux vérifications en même temps ne signalent pas deux fois.
     */
    suspend fun garderNouvelles(ids: Set<Long>): Set<Long> {
        var nouvelles = emptySet<Long>()
        dataStore.edit { preferences ->
            val connues = preferences[CLE_OFFRES_CONNUES]?.mapNotNull { it.toLongOrNull() }?.toSet()
            nouvelles = if (connues == null) emptySet() else ids - connues
            preferences[CLE_OFFRES_CONNUES] = ((connues ?: emptySet()) + ids).map { it.toString() }.toSet()
        }
        return nouvelles
    }

    private companion object {
        val CLE_OFFRES_CONNUES = stringSetPreferencesKey("offres_connues")
    }
}
