package com.postuli.app.ui.offre_detail.state_holder

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.postuli.app.common.Constants
import com.postuli.app.common.Resource
import com.postuli.app.domain.models.DemandeCandidature
import com.postuli.app.domain.models.scoreAEnvoyer
import com.postuli.app.domain.use_cases.GetCandidaturesUseCase
import com.postuli.app.domain.use_cases.GetOffreDetailUseCase
import com.postuli.app.domain.use_cases.PostulerUseCase
import com.postuli.app.domain.use_cases.RafraichirOffreUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

/**
 * Détail de l'offre dont l'identifiant est dans la route (comme CoinDetailViewModel), offline-first :
 * on observe Room, et on télécharge le détail s'il manque ou s'il a plus de 6 h.
 */
@HiltViewModel
class OffreDetailViewModel @Inject constructor(
    private val getOffreDetailUseCase: GetOffreDetailUseCase,
    private val rafraichirOffreUseCase: RafraichirOffreUseCase,
    private val getCandidaturesUseCase: GetCandidaturesUseCase,
    private val postulerUseCase: PostulerUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val _state = mutableStateOf(OffreDetailState())
    val state: State<OffreDetailState> = _state

    /** Identifiant lu dans la route « offre_detail_screen/{offreId} ». */
    private val offreId: Long? = savedStateHandle.get<String>(Constants.PARAM_OFFRE_ID)?.toLongOrNull()

    private var rafraichissement: Job? = null

    init {
        val id = offreId
        if (id == null) {
            _state.value = OffreDetailState(error = "Offre introuvable.", cacheLu = true)
        } else {
            observerOffre(id)
            observerCandidature(id)
            mettreAJour(id, forcer = false)
        }
    }

    /** Postuler (BF16) avec le score calculé par le juge de l'app ; marche hors ligne. */
    fun postuler() {
        val id = offreId ?: return
        postulerUseCase(listOf(DemandeCandidature(id, scoreAEnvoyer(_state.value.jugement)))).onEach { result ->
            when (result) {
                is Resource.Loading -> _state.value = _state.value.copy(postulationEnCours = true, messagePostulation = "")
                is Resource.Success -> _state.value = _state.value.copy(postulationEnCours = false)
                is Resource.Error -> _state.value = _state.value.copy(
                    postulationEnCours = false,
                    messagePostulation = result.message ?: "Erreur inattendue"
                )
            }
        }.launchIn(viewModelScope)
    }

    private fun observerCandidature(id: Long) {
        getCandidaturesUseCase().onEach { result ->
            val cache = result.data ?: return@onEach
            _state.value = _state.value.copy(candidature = cache.candidatures.firstOrNull { it.offreId == id })
        }.launchIn(viewModelScope)
    }

    /** Bouton « Réessayer », bandeau « Hors ligne » ou tirage vers le bas. */
    fun rafraichir() {
        offreId?.let { mettreAJour(it, forcer = true) }
    }

    private fun observerOffre(id: Long) {
        getOffreDetailUseCase(id).onEach { result ->
            when (result) {
                is Resource.Loading -> Unit
                is Resource.Success -> {
                    _state.value = _state.value.copy(
                        offreDetail = result.data?.offreDetail,
                        jugement = result.data?.jugement,
                        cacheLu = true
                    )
                }
                is Resource.Error -> {
                    _state.value = _state.value.copy(error = result.message ?: "Erreur inattendue", cacheLu = true)
                }
            }
        }.launchIn(viewModelScope)
    }

    private fun mettreAJour(id: Long, forcer: Boolean) {
        if (rafraichissement?.isActive == true) return
        rafraichissement = rafraichirOffreUseCase(id, forcer).onEach { result ->
            when (result) {
                is Resource.Loading -> {
                    _state.value = _state.value.copy(isLoading = true)
                }
                is Resource.Success -> {
                    _state.value = _state.value.copy(isLoading = false, error = "")
                }
                is Resource.Error -> {
                    _state.value = _state.value.copy(isLoading = false, error = result.message ?: "Erreur inattendue")
                }
            }
        }.launchIn(viewModelScope)
    }
}
