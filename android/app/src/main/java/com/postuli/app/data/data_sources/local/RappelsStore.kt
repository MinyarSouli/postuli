package com.postuli.app.data.data_sources.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.first

/**
 * Notifications déjà affichées, pour ne montrer chacune qu'une fois : rappels de date limite (« 12:J-3 »,
 * « 12:J-1 ») et, depuis le correctif 06, décisions des établissements (« decision:12:ACCEPTEE »).
 * Rangés dans le même DataStore que la session : la déconnexion (TokenStore.effacer) les efface aussi.
 */
class RappelsStore(private val dataStore: DataStore<Preferences>) {

    suspend fun dejaEnvoye(cle: String): Boolean = cle in (dataStore.data.first()[CLE_RAPPELS] ?: emptySet())

    suspend fun marquerEnvoye(cle: String) {
        dataStore.edit { preferences -> preferences[CLE_RAPPELS] = (preferences[CLE_RAPPELS] ?: emptySet()) + cle }
    }

    /**
     * Vrai la première fois seulement pour [cle], qui est alors enregistrée. Lecture et écriture en une seule
     * opération DataStore : deux vérifications en même temps (boucle de 30 s et worker) ne notifient pas deux fois.
     */
    suspend fun premiereFois(cle: String): Boolean {
        var nouvelle = false
        dataStore.edit { preferences ->
            val deja = preferences[CLE_RAPPELS] ?: emptySet()
            nouvelle = cle !in deja
            if (nouvelle) preferences[CLE_RAPPELS] = deja + cle
        }
        return nouvelle
    }

    private companion object {
        val CLE_RAPPELS = stringSetPreferencesKey("rappels_envoyes")
    }
}
