package com.postuli.app.data.data_sources.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * DataStore en mémoire pour les tests : même contrat (chaque modification appliquée l'une après l'autre). Le DataStore
 * sur fichier ne peut pas remplacer son fichier dans les tests JVM sous Windows.
 */
class DataStoreEnMemoire : DataStore<Preferences> {
    private val etat = MutableStateFlow(emptyPreferences())
    private val verrou = Mutex()
    override val data: StateFlow<Preferences> = etat
    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        verrou.withLock { transform(etat.value).also { etat.value = it } }
}
