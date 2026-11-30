package com.postuli.app.data.repositories

import com.postuli.app.data.data_sources.remote.EtatReseau
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Réseau lu par EtatReseau (même paire interface / implémentation que les autres repositories). */
class ReseauRepositoryImpl @Inject constructor(
    private val etatReseau: EtatReseau
) : ReseauRepository {

    override fun estConnecte(): Flow<Boolean> = etatReseau.estConnecte
}
