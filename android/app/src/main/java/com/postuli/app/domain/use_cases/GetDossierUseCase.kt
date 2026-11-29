package com.postuli.app.domain.use_cases

import com.postuli.app.common.Resource
import com.postuli.app.data.data_sources.local.entities.toDocument
import com.postuli.app.data.data_sources.local.entities.toDossier
import com.postuli.app.data.repositories.DossierRepository
import com.postuli.app.domain.models.Completude
import com.postuli.app.domain.models.DossierComplet
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject

/**
 * Dossier, pièces et complétude lus dans Room (BF3 à BF7), comme GetOffresUseCase :
 * Loading, puis un Success à chaque changement du cache (aucun appel réseau ici).
 */
class GetDossierUseCase @Inject constructor(
    private val repository: DossierRepository
) {
    operator fun invoke(): Flow<Resource<DossierComplet>> =
        combine(repository.getDossier(), repository.getDocuments()) { entite, entitesDocuments ->
            val dossier = entite?.toDossier()
            val documents = entitesDocuments.mapNotNull { it.toDocument() }.sortedBy { it.type.ordinal }
            val resultat: Resource<DossierComplet> = Resource.Success(
                DossierComplet(
                    dossier = dossier,
                    documents = documents,
                    completude = dossier?.let { Completude.calculer(it, documents) }
                )
            )
            resultat
        }
            .onStart { emit(Resource.Loading()) }
            .catch { emit(Resource.Error("Impossible de lire le dossier enregistré sur le téléphone.")) }
}
