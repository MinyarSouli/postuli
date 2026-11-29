package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.data_sources.local.entities.toDocument
import com.postuli.app.data.data_sources.local.entities.toDossier
import com.postuli.app.data.data_sources.local.entities.toOffre
import com.postuli.app.data.data_sources.local.entities.toOffreDetail
import com.postuli.app.data.repositories.DossierRepository
import com.postuli.app.data.repositories.OffreRepository
import com.postuli.app.domain.models.FiltresOffres
import com.postuli.app.domain.models.OffreJugee
import com.postuli.app.domain.models.OffresEnCache
import com.postuli.app.domain.models.classerParScore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

/**
 * Offres du cache qui passent les filtres (BF9), chacune avec le verdict du juge (BF12 à BF14),
 * classées par score si demandé (BF15). Comme GetCoinsUseCase dans Crypto, mais lues dans Room :
 * Loading, puis un Success à chaque changement des offres OU du dossier (aucun appel réseau ici).
 */
class GetOffresUseCase @Inject constructor(
    private val repository: OffreRepository,
    private val dossierRepository: DossierRepository,
    private val jugerOffre: JugerOffreUseCase
) {
    operator fun invoke(filtres: FiltresOffres): Flow<Resource<OffresEnCache>> =
        combine(
            repository.getOffres(),
            repository.getDerniereMiseAJour(),
            dossierRepository.getDossier(),
            dossierRepository.getDocuments()
        ) { entites, derniereMiseAJour, entiteDossier, entitesDocuments ->
            val dossier = entiteDossier?.toDossier()
            val documents = entitesDocuments.mapNotNull { it.toDocument() }
            val aujourdhui = LocalDate.now()
            val toutes = entites.map { it.toOffre() }
            val jugees = entites
                .filter { filtres.accepte(it.toOffre(), aujourdhui) }
                .map { entite ->
                    // Jugement possible seulement si le dossier ET le détail de l'offre (conditions, formule) sont en cache
                    val detail = entite.toOffreDetail()
                    val jugement = if (dossier != null && detail != null) jugerOffre(detail, dossier, documents) else null
                    OffreJugee(entite.toOffre(), jugement)
                }
            val resultat: Resource<OffresEnCache> = Resource.Success(
                OffresEnCache(
                    offres = if (filtres.classerParScore) classerParScore(jugees) else jugees,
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
