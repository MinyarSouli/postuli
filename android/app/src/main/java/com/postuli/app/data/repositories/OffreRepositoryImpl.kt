package com.postuli.app.data.repositories

import com.postuli.app.common.Constants
import com.postuli.app.data.data_sources.local.dao.OffreDao
import com.postuli.app.data.data_sources.local.entities.OffreEntity
import com.postuli.app.data.data_sources.remote.PostuliApi
import com.postuli.app.data.data_sources.remote.dto.toOffreEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import retrofit2.HttpException
import java.net.HttpURLConnection
import javax.inject.Inject

/** Offres offline-first : Room pour lire, l'API pour remettre Room à jour (comme CoinRepositoryImpl, plus le cache). */
class OffreRepositoryImpl @Inject constructor(
    private val api: PostuliApi,
    private val dao: OffreDao
) : OffreRepository {

    override fun getOffres(): Flow<List<OffreEntity>> = dao.getOffres()

    override fun getDerniereMiseAJour(): Flow<Long?> = dao.getDerniereMiseAJour()

    override fun getOffre(offreId: Long): Flow<OffreEntity?> = dao.getOffre(offreId)

    override suspend fun rafraichirOffres(forcer: Boolean) {
        val maintenant = System.currentTimeMillis()
        if (!forcer && estRecent(dao.getDerniereMiseAJour().first(), maintenant)) return

        // Toutes les offres visibles (ouvertes et fermées) : les filtres sont appliqués sur le téléphone,
        // ce qui les fait marcher hors ligne.
        val offres = api.getOffres(domaine = null, type = null, ville = null, ouvertes = null)
        val enCache = dao.trouverOffres().associateBy { it.id }
        dao.remplacerListe(offres.map { it.toOffreEntity(maintenant, enCache[it.id]) })
    }

    override suspend fun rafraichirOffre(offreId: Long, forcer: Boolean) {
        val maintenant = System.currentTimeMillis()
        val enCache = dao.trouverOffre(offreId)
        if (!forcer && estRecent(enCache?.detailFetchedAt, maintenant)) return

        val detail = try {
            api.getOffreById(offreId)
        } catch (e: HttpException) {
            // Le serveur gagne : une offre qu'il ne connaît plus (supprimée, remise « à valider ») quitte le cache
            if (e.code() == HttpURLConnection.HTTP_NOT_FOUND) dao.supprimer(offreId)
            throw e
        }
        dao.upsert(detail.toOffreEntity(maintenant, enCache))
    }

    /** Vrai si la donnée a été téléchargée il y a moins de 6 h. */
    private fun estRecent(telechargeLe: Long?, maintenant: Long): Boolean =
        telechargeLe != null && maintenant - telechargeLe < Constants.DUREE_VALIDITE_CACHE_MS
}
