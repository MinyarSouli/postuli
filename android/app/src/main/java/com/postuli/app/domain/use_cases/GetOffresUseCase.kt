package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.data_sources.local.entities.toOffre
import com.postuli.app.data.repositories.OffreRepository
import com.postuli.app.domain.models.FiltresOffres
import com.postuli.app.domain.models.OffresEnCache
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

/**
 * Offres du cache qui passent les filtres (BF9), comme GetCoinsUseCase dans Crypto, mais lues dans Room :
 * Loading, puis un Success à chaque changement du cache (aucun appel réseau ici).
 */
class GetOffresUseCase @Inject constructor(
    private val repository: OffreRepository
) {
    operator fun invoke(filtres: FiltresOffres): Flow<Resource<OffresEnCache>> =
        combine(repository.getOffres(), repository.getDerniereMiseAJour()) { entites, derniereMiseAJour ->
            val toutes = entites.map { it.toOffre() }
            val aujourdhui = LocalDate.now()
            val resultat: Resource<OffresEnCache> = Resource.Success(
                OffresEnCache(
                    offres = toutes.filter { filtres.accepte(it, aujourdhui) },
                    domainesDisponibles = valeursDistinctes(toutes.mapNotNull { it.domaine }),
                    villesDisponibles = valeursDistinctes(toutes.map { it.etablissement.ville }),
                    misAJourLe = derniereMiseAJour?.let { Instant.ofEpochMilli(it) }
                )
            )
            resultat
        }
            .onStart { emit(Resource.Loading()) }
            .catch { emit(Resource.Error("Impossible de lire les offres enregistrées sur le téléphone.")) }

    /** Valeurs sans doublon (majuscules ignorées), triées, pour les menus Domaine et Ville. */
    private fun valeursDistinctes(valeurs: List<String>): List<String> =
        valeurs.filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
}
