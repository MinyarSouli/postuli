package com.postuli.app.ui.profil.state_holder

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.postuli.app.common.Resource
import com.postuli.app.domain.models.SyncStatus
import com.postuli.app.domain.use_cases.GetCandidaturesUseCase
import com.postuli.app.domain.use_cases.GetDossierUseCase
import com.postuli.app.domain.use_cases.GetEtudiantConnecteUseCase
import com.postuli.app.domain.use_cases.NotificationsAutoriseesUseCase
import com.postuli.app.domain.use_cases.RafraichirCandidaturesUseCase
import com.postuli.app.domain.use_cases.SeDeconnecterUseCase
import com.postuli.app.domain.use_cases.VerifierNouvellesOffresUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

/**
 * Affiche l'étudiante connectée (lue sur le téléphone, donc aussi hors ligne) et gère la déconnexion.
 * Correctif 03 : « Vérifier maintenant » lance tout de suite la vérification des nouvelles offres
 * (et, depuis le correctif 06, relit le statut des candidatures).
 */
@HiltViewModel
class ProfilViewModel @Inject constructor(
    private val getEtudiantConnecteUseCase: GetEtudiantConnecteUseCase,
    private val seDeconnecterUseCase: SeDeconnecterUseCase,
    private val getDossierUseCase: GetDossierUseCase,
    private val getCandidaturesUseCase: GetCandidaturesUseCase,
    private val verifierNouvellesOffresUseCase: VerifierNouvellesOffresUseCase,
    private val rafraichirCandidaturesUseCase: RafraichirCandidaturesUseCase,
    private val notificationsAutoriseesUseCase: NotificationsAutoriseesUseCase
) : ViewModel() {

    private var dossierEnAttente = false
    private var candidaturesEnAttente = false
    private val _state = mutableStateOf(ProfilState())
    val state: State<ProfilState> = _state

    init {
        getEtudiant()
        surveillerEnvois()
    }

    /**
     * Suit le dossier et les candidatures du cache pour prévenir avant une déconnexion qui effacerait
     * des modifications pas encore envoyées, ou refusées par le serveur.
     */
    private fun surveillerEnvois() {
        getDossierUseCase().onEach { result ->
            val complet = result.data ?: return@onEach
            // Correctif 07 : domaines suivis, montrés dans le Profil (sans domaine, aucune nouvelle offre notifiée)
            _state.value = _state.value.copy(domainesSuivis = complet.dossier?.domaines)
            // PENDING (pas encore envoyé) ou FAILED (refusé par le serveur) : dans les deux cas, effacé à la déconnexion
            dossierEnAttente = complet.dossier?.let { it.syncStatus != SyncStatus.SYNCED } == true ||
                complet.documents.any { it.syncStatus != SyncStatus.SYNCED }
            _state.value = _state.value.copy(modificationsEnAttente = dossierEnAttente || candidaturesEnAttente)
        }.launchIn(viewModelScope)
        getCandidaturesUseCase().onEach { result ->
            val cache = result.data ?: return@onEach
            candidaturesEnAttente = cache.candidatures.any { it.syncStatus != SyncStatus.SYNCED }
            _state.value = _state.value.copy(modificationsEnAttente = dossierEnAttente || candidaturesEnAttente)
        }.launchIn(viewModelScope)
    }

    private fun getEtudiant() {
        getEtudiantConnecteUseCase().onEach { result ->
            when (result) {
                is Resource.Loading -> {
                    _state.value = _state.value.copy(isLoading = true)
                }
                is Resource.Success -> {
                    _state.value = _state.value.copy(etudiant = result.data, isLoading = false)
                }
                is Resource.Error -> {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = result.message ?: "Erreur inattendue"
                    )
                }
            }
        }.launchIn(viewModelScope)
    }

    /** À chaque retour sur le Profil : l'étudiante a peut-être changé l'autorisation dans les réglages. */
    fun verifierNotifications() {
        _state.value = _state.value.copy(notificationsAutorisees = notificationsAutoriseesUseCase())
    }

    fun verifierMaintenant() {
        if (_state.value.verificationEnCours) return
        // Correctif 06 : statuts des candidatures relus en même temps (décisions notifiées par la synchronisation)
        rafraichirCandidaturesUseCase(forcer = true).launchIn(viewModelScope)
        verifierNouvellesOffresUseCase().onEach { result ->
            _state.value = when (result) {
                is Resource.Loading -> _state.value.copy(verificationEnCours = true, messageVerification = "")
                is Resource.Success -> _state.value.copy(
                    verificationEnCours = false,
                    messageVerification = when (val nombre = result.data ?: 0) {
                        0 -> "Offres à jour : aucune nouvelle offre pour toi."
                        1 -> "1 nouvelle offre pour toi : regarde la notification."
                        else -> "$nombre nouvelles offres pour toi : regarde la notification."
                    }
                )
                is Resource.Error -> _state.value.copy(
                    verificationEnCours = false,
                    messageVerification = result.message ?: "Vérification impossible."
                )
            }
        }.launchIn(viewModelScope)
    }

    fun seDeconnecter() {
        seDeconnecterUseCase().onEach { result ->
            when (result) {
                is Resource.Loading -> {
                    _state.value = _state.value.copy(isLoading = true, error = "")
                }
                is Resource.Success -> {
                    _state.value = _state.value.copy(isLoading = false, estDeconnecte = true)
                }
                is Resource.Error -> {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = result.message ?: "Erreur inattendue"
                    )
                }
            }
        }.launchIn(viewModelScope)
    }
}
