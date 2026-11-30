package com.postuli.app.data.data_sources.remote

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.postuli.app.domain.models.AdresseServeur
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.concurrent.Executors

/*
 * Outils de la recherche du serveur (correctif 04), chacun derrière une petite interface pour être simulé dans
 * les tests (MockK). L'ordre de la recherche est dans ServeurRepositoryImpl.
 */

/** Demande à une adresse si elle est le serveur Postuli (GET /api/ping). */
interface SondeServeur {
    suspend fun repond(adresse: AdresseServeur): Boolean
}

/** Services « _postuli._tcp » annoncés en mDNS sur le réseau local, au fur et à mesure qu'ils sont trouvés. */
interface DecouverteMdns {
    fun services(): Flow<AdresseServeur>
}

/** Adresses IPv4 privées du téléphone (Wi-Fi, point d'accès du partage de connexion...). */
interface InterfacesLocales {
    fun adressesIpv4(): List<String>
}

/**
 * Sonde HTTP : GET http://hôte:port/api/ping doit répondre {"app":"postuli"}. Un autre appareil qui répond sur le
 * port 8080 n'est donc pas pris pour le serveur. Client OkHttp à part, aux délais courts, sans jeton ni HoteInterceptor.
 */
class SondeHttp(private val client: OkHttpClient) : SondeServeur {

    private val gson = Gson()

    override suspend fun repond(adresse: AdresseServeur): Boolean = withContext(Dispatchers.IO) {
        val requete = Request.Builder().url("http://${adresse.texte}/api/ping").build()
        runCatching {
            client.newCall(requete).execute().use { reponse ->
                if (!reponse.isSuccessful) return@use false
                val corps = reponse.body?.string() ?: return@use false
                gson.fromJson(corps, JsonObject::class.java)?.get("app")?.asString == "postuli"
            }
        }.getOrDefault(false)
    }
}

/**
 * Découverte mDNS avec NsdManager : cherche les services « _postuli._tcp » et renvoie l'adresse IPv4 de chacun.
 * Le flux se ferme si la recherche ne peut pas démarrer ; la recherche s'arrête quand on ne l'écoute plus.
 */
class DecouverteNsd(private val context: Context) : DecouverteMdns {

    override fun services(): Flow<AdresseServeur> = callbackFlow {
        val nsd = context.getSystemService(NsdManager::class.java)
        if (nsd == null) {
            close()
            return@callbackFlow
        }
        val ecouteur = object : NsdManager.DiscoveryListener {
            override fun onServiceFound(service: NsdServiceInfo) {
                resoudre(nsd, service) { adresse -> trySend(adresse) }
            }
            override fun onStartDiscoveryFailed(type: String, code: Int) {
                close()
            }
            override fun onDiscoveryStarted(type: String) = Unit
            override fun onDiscoveryStopped(type: String) = Unit
            override fun onServiceLost(service: NsdServiceInfo) = Unit
            override fun onStopDiscoveryFailed(type: String, code: Int) = Unit
        }
        nsd.discoverServices(TYPE_SERVICE, NsdManager.PROTOCOL_DNS_SD, ecouteur)
        awaitClose { runCatching { nsd.stopServiceDiscovery(ecouteur) } }
    }

    /** Adresse IPv4 et port d'un service trouvé (Android 14+ : nouvelle API ; avant : resolveService). */
    private fun resoudre(nsd: NsdManager, service: NsdServiceInfo, trouve: (AdresseServeur) -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val rappel = object : NsdManager.ServiceInfoCallback {
                override fun onServiceUpdated(info: NsdServiceInfo) {
                    info.hostAddresses.filterIsInstance<Inet4Address>().forEach {
                        trouve(AdresseServeur(it.hostAddress ?: return@forEach, info.port))
                    }
                    runCatching { nsd.unregisterServiceInfoCallback(this) }
                }
                override fun onServiceInfoCallbackRegistrationFailed(code: Int) = Unit
                override fun onServiceLost() = Unit
                override fun onServiceInfoCallbackUnregistered() = Unit
            }
            runCatching { nsd.registerServiceInfoCallback(service, executeur, rappel) }
        } else {
            resoudreAncienneApi(nsd, service, trouve)
        }
    }

    /** resolveService et NsdServiceInfo.host : seule façon de faire avant Android 14 (dépréciés à partir de 14). */
    @Suppress("DEPRECATION")
    private fun resoudreAncienneApi(nsd: NsdManager, service: NsdServiceInfo, trouve: (AdresseServeur) -> Unit) {
        runCatching {
            nsd.resolveService(service, object : NsdManager.ResolveListener {
                override fun onServiceResolved(info: NsdServiceInfo) {
                    val hote = info.host
                    if (hote is Inet4Address) hote.hostAddress?.let { trouve(AdresseServeur(it, info.port)) }
                }
                override fun onResolveFailed(info: NsdServiceInfo, code: Int) = Unit
            })
        }
    }

    private companion object {
        const val TYPE_SERVICE = "_postuli._tcp"
        val executeur = Executors.newSingleThreadExecutor()
    }
}

/** Les cartes réseau actives du téléphone : Wi-Fi, et le point d'accès quand le PC est sur le partage de connexion. */
class InterfacesSysteme : InterfacesLocales {
    override fun adressesIpv4(): List<String> = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { carte -> carte.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .filter { it.isSiteLocalAddress }
            .mapNotNull { it.hostAddress }
            .distinct()
    }.getOrDefault(emptyList())
}
