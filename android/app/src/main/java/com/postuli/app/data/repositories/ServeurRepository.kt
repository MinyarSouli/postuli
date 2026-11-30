package com.postuli.app.data.repositories

import com.postuli.app.domain.models.AdresseServeur
import kotlinx.coroutines.flow.Flow

/**
 * Adresse du serveur et sa recherche automatique sur le réseau local (correctif 04, version debug seulement).
 * En release, l'adresse est toujours celle de Constants.BASE_URL et aucune recherche n'a lieu.
 */
interface ServeurRepository {
    /** L'adresse utilisée maintenant, et chacun de ses changements. */
    fun observerAdresse(): Flow<AdresseServeur>

    /** Vrai si le serveur Postuli répond à cette adresse (GET /api/ping). */
    suspend fun repond(adresse: AdresseServeur): Boolean

    /**
     * Trouve le serveur : la dernière adresse connue d'abord, puis mDNS (3 s), 127.0.0.1:8080 (câble USB),
     * 10.0.2.2:8080 (émulateur), puis le balayage des sous-réseaux du téléphone. L'adresse trouvée est enregistrée.
     * Renvoie null si rien ne répond. Sans [forcer], une recherche ratée il y a moins de 30 s n'est pas refaite
     * (hors ligne, chaque requête ratée ne doit pas relancer une recherche).
     */
    suspend fun rechercher(forcer: Boolean): AdresseServeur?

    /** Enregistre une adresse saisie à la main, seulement si le serveur y répond ; renvoie vrai si c'est fait. */
    suspend fun definir(adresse: AdresseServeur): Boolean
}
