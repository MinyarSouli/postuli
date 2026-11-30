package com.postuli.app.domain.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/** Adresse du serveur saisie à la main, et adresses du sous-réseau à sonder (correctif 04). */
class AdresseServeurTest {

    @Test
    fun `saisie - port 8080 par defaut, port donne, prefixe http et chemin ignores`() {
        assertEquals(AdresseServeur("192.168.1.111", 8080), AdresseServeur.lire("192.168.1.111"))
        assertEquals(AdresseServeur("127.0.0.1", 8080), AdresseServeur.lire(" 127.0.0.1:8080 "))
        assertEquals(AdresseServeur("192.168.43.20", 9090), AdresseServeur.lire("http://192.168.43.20:9090/api/v1/"))
        assertEquals(AdresseServeur("localhost", 8080), AdresseServeur.lire("localhost"))
    }

    @Test
    fun `saisie invalide - refusee`() {
        listOf("", "192.168.1", "192.168.1.300", "192.168.1.111:", "192.168.1.111:abc", "192.168.1.111:70000", "mon pc")
            .forEach { assertNull(it, AdresseServeur.lire(it)) }
    }

    @Test
    fun `url de l'API et adresse de Constants`() {
        assertEquals("http://192.168.1.111:8080/api/v1/", AdresseServeur("192.168.1.111").urlApi)
        assertEquals(AdresseServeur("10.0.2.2", 8080), AdresseServeur.depuisUrl("http://10.0.2.2:8080/api/v1/"))
    }

    @Test
    fun `sous-reseau - x_1 a x_254 sans le telephone`() {
        val adresses = adressesDuSousReseau("192.168.43.17")
        assertEquals(253, adresses.size)
        assertEquals("192.168.43.1", adresses.first())
        assertEquals("192.168.43.254", adresses.last())
        assertFalse("192.168.43.17" in adresses)
        assertEquals(emptyList<String>(), adressesDuSousReseau("pas une ip"))
    }
}
