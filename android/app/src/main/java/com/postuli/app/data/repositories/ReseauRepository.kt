package com.postuli.app.data.repositories

import kotlinx.coroutines.flow.Flow

/** État du réseau du téléphone, pour le bandeau « Hors ligne » et la mise à jour au retour du réseau. */
interface ReseauRepository {
    /** Vrai quand un réseau est disponible ; émet à chaque changement. */
    fun estConnecte(): Flow<Boolean>
}
