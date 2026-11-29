package com.postuli.app.ui.offre_list.state_holder

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.postuli.app.common.Resource
import com.postuli.app.domain.models.FiltresOffres
import com.postuli.app.domain.use_cases.GetOffresUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

/** Charge la liste des offres et relance la recherche quand un filtre change (comme CoinListViewModel). */
@HiltViewModel
class OffreListViewModel @Inject constructor(
    private val getOffresUseCase: GetOffresUseCase
) : ViewModel() {
    private val _state = mutableStateOf(OffreListState())
    val state: State<OffreListState> = _state

    /** Recherche en cours : annulée si l'étudiante change de filtre avant la réponse. */
    private var chargement: Job? = null

    init {
        getOffres()
    }

    fun onFiltresChange(filtres: FiltresOffres) {
        if (filtres == _state.value.filtres) return
        _state.value = _state.value.copy(filtres = filtres)
        getOffres()
    }

    /** Revient aux filtres par défaut (offres ouvertes seulement). */
    fun effacerFiltres() {
        onFiltresChange(FiltresOffres())
    }

    fun reessayer() {
        getOffres()
    }

    private fun getOffres() {
        chargement?.cancel()
        chargement = getOffresUseCase(_state.value.filtres).onEach { result ->
            when (result) {
                is Resource.Loading -> {
                    _state.value = _state.value.copy(isLoading = true, error = "")
                }
                is Resource.Success -> {
                    val offres = result.data ?: emptyList()
                    _state.value = _state.value.copy(
                        offres = offres,
                        isLoading = false,
                        domainesDisponibles = fusionner(_state.value.domainesDisponibles, offres.mapNotNull { it.domaine }),
                        villesDisponibles = fusionner(_state.value.villesDisponibles, offres.map { it.etablissement.ville })
                    )
                }
                is Resource.Error -> {
                    _state.value = _state.value.copy(
                        offres = emptyList(),
                        isLoading = false,
                        error = result.message ?: "Erreur inattendue"
                    )
                }
            }
        }.launchIn(viewModelScope)
    }

    /** Ajoute les nouvelles valeurs aux anciennes, sans doublon (majuscules ignorées), triées. */
    private fun fusionner(anciennes: List<String>, nouvelles: List<String>): List<String> =
        (anciennes + nouvelles)
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
}
