package com.postuli.app.data.data_sources.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Dit si le téléphone a un réseau (Wi-Fi ou données mobiles), en écoutant le ConnectivityManager d'Android.
 * C'est l'état du TÉLÉPHONE : avec un réseau, le serveur peut quand même être injoignable (PC éteint) ;
 * les écrans combinent donc cet état avec le résultat de leur dernière mise à jour.
 * On ne demande pas un accès Internet « validé » : un Wi-Fi sans Internet suffit pour joindre le PC.
 */
class EtatReseau(private val context: Context) {

    /** Vrai quand un réseau est disponible ; émet à chaque changement (mode avion, Wi-Fi coupé...). */
    val estConnecte: Flow<Boolean> = callbackFlow {
        val gestionnaire = context.getSystemService(ConnectivityManager::class.java)
        val ecoute = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(true)
            }

            override fun onCapabilitiesChanged(network: Network, capacites: NetworkCapabilities) {
                trySend(capacites.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            }

            override fun onLost(network: Network) {
                trySend(false)
            }
        }
        // État de départ : Android ne prévient pas s'il n'y a aucun réseau au moment de l'inscription
        val capacites = gestionnaire.getNetworkCapabilities(gestionnaire.activeNetwork)
        trySend(capacites?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true)
        gestionnaire.registerDefaultNetworkCallback(ecoute)
        awaitClose { gestionnaire.unregisterNetworkCallback(ecoute) }
    }.distinctUntilChanged()
}
