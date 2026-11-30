package com.postuli.app.data.data_sources.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Offres déjà signalées (correctif 03) : premier passage silencieux, puis chaque offre n'est signalée qu'une fois.
 * DataStore en mémoire (le DataStore sur fichier ne peut pas remplacer son fichier dans les tests JVM sous Windows).
 */
class OffresConnuesStoreTest {

    /** Même contrat que DataStore : chaque modification est appliquée l'une après l'autre. */
    private class DataStoreEnMemoire : DataStore<Preferences> {
        private val etat = MutableStateFlow(emptyPreferences())
        private val verrou = Mutex()
        override val data: StateFlow<Preferences> = etat
        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            verrou.withLock { transform(etat.value).also { etat.value = it } }
    }

    private val store = OffresConnuesStore(DataStoreEnMemoire())

    @Test
    fun `premier passage silencieux, puis seules les nouvelles offres, une seule fois`() = runBlocking {
        assertEquals(emptySet<Long>(), store.garderNouvelles(setOf(1, 2)))
        assertEquals(setOf(3L), store.garderNouvelles(setOf(1, 2, 3)))
        assertEquals(emptySet<Long>(), store.garderNouvelles(setOf(1, 2, 3)))
    }

    @Test
    fun `premier passage sans offre - la suivante est bien signalee`() = runBlocking {
        assertEquals(emptySet<Long>(), store.garderNouvelles(emptySet()))
        assertEquals(setOf(7L), store.garderNouvelles(setOf(7)))
    }
}
