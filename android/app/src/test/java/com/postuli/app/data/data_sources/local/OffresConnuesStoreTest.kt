package com.postuli.app.data.data_sources.local

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Offres déjà signalées (correctif 03) : premier passage silencieux, puis chaque offre n'est signalée qu'une fois.
 * DataStore en mémoire (DataStoreEnMemoire).
 */
class OffresConnuesStoreTest {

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
