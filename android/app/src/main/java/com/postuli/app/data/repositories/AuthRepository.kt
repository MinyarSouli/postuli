package com.postuli.app.data.repositories

import com.postuli.app.domain.models.Etudiant
import kotlinx.coroutines.flow.Flow

/** Accès au compte de l'étudiante (comme CoinRepository dans Crypto). */
interface AuthRepository {
    /** Connexion : enregistre la session et renvoie l'étudiante. */
    suspend fun seConnecter(email: String, motDePasse: String): Etudiant

    /** Inscription : le compte est créé et l'étudiante est connectée directement. */
    suspend fun sInscrire(nom: String, prenom: String, email: String, motDePasse: String): Etudiant

    /** L'étudiante connectée (null sans session), lue dans DataStore. */
    fun getEtudiantConnecte(): Flow<Etudiant?>

    /** Déconnexion : efface le jeton, les informations enregistrées et le dossier gardé sur le téléphone. */
    suspend fun seDeconnecter()
}
