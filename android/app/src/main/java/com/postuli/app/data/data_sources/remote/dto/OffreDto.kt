package com.postuli.app.data.data_sources.remote.dto

import com.postuli.app.domain.models.Offre
import com.postuli.app.domain.models.StatutOffre
import com.postuli.app.domain.models.TypeOffre
import java.time.LocalDate

/** Une offre de la liste GET /offres (comme CoinDto dans Crypto). Les dates arrivent en texte « yyyy-MM-dd ». */
data class OffreDto(
    val id: Long,
    val titre: String,
    val type: String?,
    val domaine: String?,
    val etablissement: EtablissementDto,
    val nbPlaces: Int?,
    val dateOuverture: String?,
    val dateLimite: String?,
    val statut: String?
)

fun OffreDto.toOffre(): Offre {
    return Offre(
        id = id,
        titre = titre,
        type = TypeOffre.depuis(type),
        domaine = domaine,
        etablissement = etablissement.toEtablissement(),
        nbPlaces = nbPlaces,
        dateOuverture = dateOuverture?.let { LocalDate.parse(it) },
        dateLimite = dateLimite?.let { LocalDate.parse(it) },
        statut = StatutOffre.depuis(statut)
    )
}
