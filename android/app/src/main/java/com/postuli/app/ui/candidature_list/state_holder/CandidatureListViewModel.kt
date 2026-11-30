package com.postuli.app.ui.candidature_list.state_holder

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.postuli.app.common.Resource
import com.postuli.app.domain.models.StatutCandidature
import com.postuli.app.domain.models.candidaturesUrgentes
import com.postuli.app.domain.use_cases.ChangerStatutCandidatureUseCase
import com.postuli.app.domain.use_cases.GetCandidaturesUseCase
import com.postuli.app.domain.use_cases.ObserverReseauUseCase
import com.postuli.app.domain.use_cases.RafraichirCandidaturesUseCase
import com.postuli.app.domain.use_cases.RetirerCandidatureUseCase
import com.postuli.app.ui.reessayerAuRetourDuReseau
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

/**
 * Mes candidatures (BF18, BF19), offline-first comme la liste des offres : on observe Room, on relit le serveur
 * si le cache a plus de 6 h ou sur tirage, et on met à jour les statuts (envoyés par SyncWorker).
 */
@HiltViewModel
class CandidatureListViewModel @Inject constructor(
    private val getCandidaturesUseCase: GetCandidaturesUseCase,
    private val rafraichirCandidaturesUseCase: RafraichirCandidaturesUseCase,
    private val changerStatutCandidatureUseCase: ChangerStatutCandidatureUseCase,
    private val retirerCandidatureUseCase: RetirerCandidatureUseCase,
    private val observerReseauUseCase: ObserverReseauUseCase
) : ViewModel() {
    private val _state = mutableStateOf(CandidatureListState())
    val state: State<CandidatureListState> = _state

    private var rafraichissement: Job? = null

    init {
        observerCandidatures()
        observerReseau()
        mettreAJour(forcer = false)
    }

    fun rafraichir() {
        mettreAJour(forcer = true)
    }

    fun changerStatut(offreId: Long, statut: StatutCandidature) {
        lancerAction(changerStatutCandidatureUseCase(offreId, statut))
    }

    fun retirer(offreId: Long) {
        lancerAction(retirerCandidatureUseCase(offreId))
    }

    fun effacerMessage() {
        _state.value = _state.value.copy(messageAction = "")
    }

    private fun observerCandidatures() {
        getCandidaturesUseCase().onEach { result ->
            when (result) {
                is Resource.Loading -> Unit
                is Resource.Success -> {
                    val cache = result.data ?: return@onEach
                    _state.value = _state.value.copy(
                        candidatures = cache.candidatures,
                        urgentes = candidaturesUrgentes(cache.candidatures),
                        misAJourLe = cache.misAJourLe,
                        cacheLu = true
                    )
                }
                is Resource.Error -> {
                    _state.value = _state.value.copy(error = result.message ?: "Erreur inattendue", cacheLu = true)
                }
            }
        }.launchIn(viewModelScope)
    }

    private fun mettreAJour(forcer: Boolean) {
        if (rafraichissement?.isActive == true) return
        rafraichissement = rafraichirCandidaturesUseCase(forcer).onEach { result ->
            when (result) {
                is Resource.Loading -> _state.value = _state.value.copy(isLoading = true)
                is Resource.Success -> _state.value = _state.value.copy(isLoading = false, error = "")
                is Resource.Error -> _state.value = _state.value.copy(
                    isLoading = false,
                    error = result.message ?: "Erreur inattendue"
                )
            }
        }.launchIn(viewModelScope)
    }

    private fun lancerAction(action: Flow<Resource<Unit>>) {
        action.onEach { result ->
            if (result is Resource.Error) {
                _state.value = _state.value.copy(messageAction = result.message ?: "Erreur inattendue")
            }
        }.launchIn(viewModelScope)
    }

    /** Suit le réseau : bandeau « Hors ligne » sans réseau, nouvel essai de la mise à jour ratée à son retour. */
    private fun observerReseau() {
        observerReseauUseCase().onEach { result ->
            val connecte = result.data ?: return@onEach
            val avant = _state.value.reseauDisponible
            _state.value = _state.value.copy(reseauDisponible = connecte)
            if (reessayerAuRetourDuReseau(avant, connecte, _state.value.error)) rafraichir()
        }.launchIn(viewModelScope)
    }
}
