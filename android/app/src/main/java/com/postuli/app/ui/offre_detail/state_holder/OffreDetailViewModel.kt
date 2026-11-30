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
import com.postuli.app.domain.use_cases.ObserverReseauUseCase
import com.postuli.app.domain.use_cases.PostulerUseCase
import com.postuli.app.domain.use_cases.RafraichirOffreUseCase
import com.postuli.app.ui.reessayerAuRetourDuReseau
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
    savedStateHandle: SavedStateHandle,
    private val observerReseauUseCase: ObserverReseauUseCase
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
            observerReseau()
            mettreAJour(id, forcer = false)
        }
    }

    /**
     * Postuler (BF16) avec le score et le verdict du juge de l'app ; marche hors ligne. Verdict « Éligible » :
     * le serveur envoie tout seul au site de démonstration (correctif 03).
     */
    fun postuler() {
        val id = offreId ?: return
        val jugement = _state.value.jugement
        val demande = DemandeCandidature(id, scoreAEnvoyer(jugement), jugement?.eligibilite?.statut)
        postulerUseCase(listOf(demande)).onEach { result ->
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
