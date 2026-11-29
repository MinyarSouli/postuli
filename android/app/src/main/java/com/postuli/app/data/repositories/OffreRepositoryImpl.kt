package com.postuli.app.data.repositories

import com.postuli.app.data.data_sources.remote.PostuliApi
import com.postuli.app.data.data_sources.remote.dto.OffreDetailDto
import com.postuli.app.data.data_sources.remote.dto.OffreDto
import com.postuli.app.domain.models.FiltresOffres
import javax.inject.Inject

/** Appelle l'API des offres (comme CoinRepositoryImpl dans Crypto). */
class OffreRepositoryImpl @Inject constructor(
    private val api: PostuliApi
) : OffreRepository {

    override suspend fun getOffres(filtres: FiltresOffres): List<OffreDto> {
        return api.getOffres(
            domaine = filtres.domaine,
            type = filtres.type?.name,
            ville = filtres.ville,
            // Sans le filtre « ouvertes », on n'envoie rien (le serveur renvoie ouvertes et fermées)
            ouvertes = if (filtres.ouvertesUniquement) true else null
        )
    }

    override suspend fun getOffreById(offreId: Long): OffreDetailDto {
        return api.getOffreById(offreId)
    }
}
