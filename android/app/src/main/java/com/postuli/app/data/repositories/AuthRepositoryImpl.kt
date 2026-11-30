package com.postuli.app.data.repositories

import androidx.work.WorkManager
import com.postuli.app.data.data_sources.local.TokenStore
import com.postuli.app.data.data_sources.remote.PostuliApi
import com.postuli.app.data.data_sources.remote.dto.AuthResponseDto
import com.postuli.app.data.data_sources.remote.dto.LoginRequestDto
import com.postuli.app.data.data_sources.remote.dto.RegisterRequestDto
import com.postuli.app.data.data_sources.remote.dto.toEtudiant
import com.postuli.app.data.sync.VerificationWorker
import com.postuli.app.domain.models.Etudiant
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Appelle l'API d'authentification puis garde la session dans TokenStore (comme CoinRepositoryImpl).
 * Room ne garde que les données de l'étudiante connectée : elles sont effacées à la déconnexion,
 * et à la connexion d'un autre compte sur le même téléphone.
 */
class AuthRepositoryImpl @Inject constructor(
    private val api: PostuliApi,
    private val tokenStore: TokenStore,
    private val dossierRepository: DossierRepository,
    private val candidatureRepository: CandidatureRepository,
    private val notificationRepository: NotificationRepository,
    private val workManager: WorkManager
) : AuthRepository {

    override suspend fun seConnecter(email: String, motDePasse: String): Etudiant {
        return enregistrerSession(api.login(LoginRequestDto(email, motDePasse)))
    }

    override suspend fun sInscrire(nom: String, prenom: String, email: String, motDePasse: String): Etudiant {
        return enregistrerSession(api.register(RegisterRequestDto(nom, prenom, email, motDePasse)))
    }

    override fun getEtudiantConnecte(): Flow<Etudiant?> = tokenStore.etudiant

    override suspend fun seDeconnecter() {
        tokenStore.effacer()
        dossierRepository.effacerDonneesLocales()
        candidatureRepository.effacerDonneesLocales()
    }

    private suspend fun enregistrerSession(reponse: AuthResponseDto): Etudiant {
        val etudiant = reponse.etudiant.toEtudiant()
        tokenStore.enregistrer(reponse.token, etudiant)
        dossierRepository.preparerSession(etudiant.id)
        candidatureRepository.preparerSession(etudiant.id)
        // Notifications push (phase 16) : facultatif, un échec ne doit pas empêcher la connexion
        runCatching { notificationRepository.enregistrerAppareil() }
        // Hors ligne : télécharge tout de suite dossier, offres (avec leurs détails) et candidatures,
        // pour que l'app marche sans réseau même si l'étudiante n'ouvre pas chaque onglet
        VerificationWorker.lancerMaintenant(workManager)
        return etudiant
    }
}
