package com.postuli.app.data.data_sources.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.postuli.app.domain.models.AdresseServeur
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow

/**
 * Dernière adresse du serveur qui a répondu (correctif 04), dans un DataStore À PART (fichier « serveur ») :
 * elle n'est pas effacée à la déconnexion (ce n'est pas une donnée personnelle) et sert au prochain lancement.
 * Elle est aussi gardée en mémoire : HoteInterceptor la lit à chaque requête sans relire le disque.
 */
class AdresseServeurStore(
    private val dataStore: DataStore<Preferences>,
    /** Adresse de Constants.BASE_URL, utilisée tant qu'aucune n'a été trouvée. */
    private val parDefaut: AdresseServeur
) {
    private val courante = MutableStateFlow<AdresseServeur?>(null)

    /** L'adresse utilisée maintenant : la dernière enregistrée, sinon celle par défaut. */
    suspend fun lire(): AdresseServeur {
        courante.value?.let { return it }
        val enregistree = dataStore.data.first()[CLE_ADRESSE]?.let { AdresseServeur.lire(it) } ?: parDefaut
        courante.compareAndSet(null, enregistree)
        return courante.value ?: enregistree
    }

    fun observer(): Flow<AdresseServeur> = flow {
        emit(lire())
        emitAll(courante.filterNotNull())
    }.distinctUntilChanged()

    suspend fun enregistrer(adresse: AdresseServeur) {
        dataStore.edit { it[CLE_ADRESSE] = adresse.texte }
        courante.value = adresse
    }

    private companion object {
        val CLE_ADRESSE = stringPreferencesKey("adresse_serveur")
    }
}
