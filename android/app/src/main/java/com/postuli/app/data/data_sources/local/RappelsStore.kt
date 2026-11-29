package com.postuli.app.data.data_sources.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.first

/**
 * Rappels de date limite déjà affichés (« 12:J-3 », « 12:J-1 »), pour ne montrer chaque rappel qu'une fois.
 * Rangés dans le même DataStore que la session : la déconnexion (TokenStore.effacer) les efface aussi.
 */
class RappelsStore(private val dataStore: DataStore<Preferences>) {

    suspend fun dejaEnvoye(cle: String): Boolean = cle in (dataStore.data.first()[CLE_RAPPELS] ?: emptySet())

    suspend fun marquerEnvoye(cle: String) {
        dataStore.edit { preferences -> preferences[CLE_RAPPELS] = (preferences[CLE_RAPPELS] ?: emptySet()) + cle }
    }

    private companion object {
        val CLE_RAPPELS = stringSetPreferencesKey("rappels_envoyes")
    }
}
