package com.postuli.app.data.repositories

import com.postuli.app.data.data_sources.local.AdresseServeurStore
import com.postuli.app.data.data_sources.remote.DecouverteMdns
import com.postuli.app.data.data_sources.remote.InterfacesLocales
import com.postuli.app.data.data_sources.remote.SondeServeur
import com.postuli.app.domain.models.AdresseServeur
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Recherche du serveur (correctif 04) avec la sonde, le mDNS et les cartes réseau simulés par MockK :
 * dernière adresse d'abord, puis mDNS, secours (USB, émulateur), balayage du sous-réseau ; adresse enregistrée.
 */
class ServeurRepositoryImplTest {

    private val ancienne = AdresseServeur("192.168.1.37")
    private val pc = AdresseServeur("192.168.1.111")

    private val store = mockk<AdresseServeurStore>(relaxed = true)
    private val sonde = mockk<SondeServeur>()
    private val mdns = mockk<DecouverteMdns>()
    private val interfaces = mockk<InterfacesLocales>()
    private var maintenant = 0L

    private fun repository(actif: Boolean = true) =
        ServeurRepositoryImpl(store, sonde, mdns, interfaces, actif, delaiMdnsMs = 100, horloge = { maintenant })

    init {
        coEvery { store.lire() } returns ancienne
        coEvery { sonde.repond(any()) } returns false
        every { interfaces.adressesIpv4() } returns listOf("192.168.1.20")
        every { mdns.services() } returns emptyFlow()
    }

    @Test
    fun `derniere adresse qui repond - gardee, ni mDNS ni balayage`() = runBlocking {
        coEvery { sonde.repond(ancienne) } returns true

        assertEquals(ancienne, repository().rechercher(forcer = false))

        verify(exactly = 0) { mdns.services() }
        coVerify(exactly = 1) { sonde.repond(any()) }
        coVerify(exactly = 0) { store.enregistrer(any()) }
    }

    @Test
    fun `mDNS trouve le PC - enregistre, pas de balayage`() = runBlocking {
        every { mdns.services() } returns flowOf(AdresseServeur("192.168.56.1"), pc)
        coEvery { sonde.repond(pc) } returns true

        assertEquals(pc, repository().rechercher(forcer = false))

        coVerify { store.enregistrer(pc) }
        coVerify(exactly = 0) { sonde.repond(AdresseServeur("192.168.1.1")) }
    }

    @Test
    fun `mDNS muet pendant le delai - cable USB essaye avant le balayage`() = runBlocking {
        every { mdns.services() } returns flow { awaitCancellation() }
        val usb = AdresseServeur("127.0.0.1")
        coEvery { sonde.repond(usb) } returns true

        assertEquals(usb, repository().rechercher(forcer = false))

        coVerify { store.enregistrer(usb) }
        coVerify(exactly = 0) { sonde.repond(AdresseServeur("192.168.1.1")) }
    }

    @Test
    fun `balayage - x_1 a x_254 sauf le telephone, le PC est trouve et enregistre`() = runBlocking {
        coEvery { sonde.repond(pc) } returns true

        assertEquals(pc, repository().rechercher(forcer = false))

        coVerify { store.enregistrer(pc) }
        coVerify(exactly = 0) { sonde.repond(AdresseServeur("192.168.1.20")) }
    }

    @Test
    fun `rien ne repond - null, adresse inchangee, pas de nouvelle recherche avant 30 s sauf si forcee`() = runBlocking {
        val repository = repository()

        assertNull(repository.rechercher(forcer = false))
        coVerify(exactly = 0) { store.enregistrer(any()) }
        coVerify { sonde.repond(AdresseServeur("192.168.1.254")) }

        // 10 s plus tard, une requête échoue encore : seule la dernière adresse est sondée
        maintenant = 10_000
        assertNull(repository.rechercher(forcer = false))
        verify(exactly = 1) { mdns.services() }

        // « Rechercher le serveur » : recherche complète, même juste après un échec
        assertNull(repository.rechercher(forcer = true))
        verify(exactly = 2) { mdns.services() }
    }

    @Test
    fun `mode avion - ni mDNS ni balayage, seulement les secours`() = runBlocking {
        every { interfaces.adressesIpv4() } returns emptyList()

        assertNull(repository().rechercher(forcer = false))

        verify(exactly = 0) { mdns.services() }
        coVerify(exactly = 1 + ServeurRepositoryImpl.SECOURS.size) { sonde.repond(any()) }
    }

    @Test
    fun `release - aucune recherche`() = runBlocking {
        assertNull(repository(actif = false).rechercher(forcer = true))

        coVerify(exactly = 0) { sonde.repond(any()) }
    }

    @Test
    fun `adresse saisie - enregistree seulement si le serveur y repond`() = runBlocking {
        coEvery { sonde.repond(pc) } returns true

        assertEquals(true, repository().definir(pc))
        assertEquals(false, repository().definir(ancienne))

        coVerify(exactly = 1) { store.enregistrer(pc) }
        coVerify(exactly = 0) { store.enregistrer(ancienne) }
    }
}
