package com.postuli.app.data.repositories

import com.postuli.app.data.data_sources.local.AdresseServeurStore
import com.postuli.app.data.data_sources.remote.DecouverteMdns
import com.postuli.app.data.data_sources.remote.InterfacesLocales
import com.postuli.app.data.data_sources.remote.SondeServeur
import com.postuli.app.domain.models.AdresseServeur
import com.postuli.app.domain.models.adressesDuSousReseau
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Recherche du serveur (correctif 04). Une seule recherche à la fois (Mutex) : si plusieurs requêtes échouent en même
 * temps, la première cherche, les suivantes trouvent la nouvelle adresse déjà enregistrée.
 */
class ServeurRepositoryImpl(
    private val store: AdresseServeurStore,
    private val sonde: SondeServeur,
    private val mdns: DecouverteMdns,
    private val interfaces: InterfacesLocales,
    /** Faux en release : aucune recherche, adresse fixe. */
    private val actif: Boolean,
    private val delaiMdnsMs: Long = DELAI_MDNS_MS,
    private val horloge: () -> Long = System::currentTimeMillis
) : ServeurRepository {

    private val verrou = Mutex()
    private var dernierEchec: Long? = null

    override fun observerAdresse(): Flow<AdresseServeur> = store.observer()

    override suspend fun repond(adresse: AdresseServeur): Boolean = sonde.repond(adresse)

    override suspend fun rechercher(forcer: Boolean): AdresseServeur? {
        if (!actif) return null
        return verrou.withLock {
            val actuelle = store.lire()
            val echecRecent = dernierEchec?.let { horloge() - it < DELAI_ENTRE_RECHERCHES_MS } == true
            when {
                // La dernière adresse connue d'abord : la recherche n'a lieu que si elle ne répond pas
                sonde.repond(actuelle) -> actuelle
                !forcer && echecRecent -> null
                else -> {
                    val trouvee = chercher(actuelle)
                    if (trouvee != null) {
                        store.enregistrer(trouvee)
                        dernierEchec = null
                    } else {
                        dernierEchec = horloge()
                    }
                    trouvee
                }
            }
        }
    }

    override suspend fun definir(adresse: AdresseServeur): Boolean {
        if (!sonde.repond(adresse)) return false
        verrou.withLock {
            store.enregistrer(adresse)
            dernierEchec = null
        }
        return true
    }

    private suspend fun chercher(actuelle: AdresseServeur): AdresseServeur? {
        val ipsTelephone = interfaces.adressesIpv4()
        // Sans réseau local (mode avion), ni mDNS ni balayage : seul le câble USB peut encore marcher
        if (ipsTelephone.isNotEmpty()) {
            withTimeoutOrNull(delaiMdnsMs) { mdns.services().firstOrNull { sonde.repond(it) } }?.let { return it }
        }
        SECOURS.filter { it != actuelle }.firstOrNull { sonde.repond(it) }?.let { return it }
        val candidats = ipsTelephone.flatMap { adressesDuSousReseau(it) }
            .filter { it !in ipsTelephone }
            .distinct()
            .map { AdresseServeur(it) }
            .filter { it != actuelle }
        return balayer(candidats)
    }

    /** Sonde les candidats en parallèle ([PARALLELE] à la fois) ; s'arrête dès qu'un serveur répond. */
    private suspend fun balayer(candidats: List<AdresseServeur>): AdresseServeur? = coroutineScope {
        if (candidats.isEmpty()) return@coroutineScope null
        val resultat = CompletableDeferred<AdresseServeur?>()
        val limite = Semaphore(PARALLELE)
        val sondes = candidats.map { candidat ->
            launch {
                limite.withPermit {
                    if (!resultat.isCompleted && sonde.repond(candidat)) resultat.complete(candidat)
                }
            }
        }
        val fin = launch {
            sondes.joinAll()
            resultat.complete(null)
        }
        val trouve = resultat.await()
        sondes.forEach { it.cancel() }
        fin.cancel()
        trouve
    }

    companion object {
        const val DELAI_MDNS_MS = 3_000L
        const val DELAI_ENTRE_RECHERCHES_MS = 30_000L
        const val PARALLELE = 64

        /** Câble USB (adb reverse tcp:8080 tcp:8080), puis émulateur Android. */
        val SECOURS = listOf(AdresseServeur("127.0.0.1"), AdresseServeur("10.0.2.2"))
    }
}
