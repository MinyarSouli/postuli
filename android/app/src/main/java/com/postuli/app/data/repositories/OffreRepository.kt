package com.postuli.app.data.repositories

import com.postuli.app.data.data_sources.remote.dto.OffreDetailDto
import com.postuli.app.data.data_sources.remote.dto.OffreDto
import com.postuli.app.domain.models.FiltresOffres

/** Accès aux offres (comme CoinRepository dans Crypto). Phase 9 : réseau seul ; le cache Room arrive en phase 10. */
interface OffreRepository {
    suspend fun getOffres(filtres: FiltresOffres): List<OffreDto>
    suspend fun getOffreById(offreId: Long): OffreDetailDto
}
