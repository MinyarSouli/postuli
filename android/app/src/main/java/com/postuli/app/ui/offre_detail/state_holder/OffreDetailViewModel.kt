package com.postuli.app.ui.offre_detail.state_holder

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.postuli.app.common.Constants
import com.postuli.app.common.Resource
import com.postuli.app.domain.use_cases.GetOffreDetailUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

/** Charge le détail de l'offre dont l'identifiant est dans la route (comme CoinDetailViewModel). */
@HiltViewModel
class OffreDetailViewModel @Inject constructor(
    private val getOffreDetailUseCase: GetOffreDetailUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val _state = mutableStateOf(OffreDetailState())
    val state: State<OffreDetailState> = _state

    /** Identifiant lu dans la route « offre_detail_screen/{offreId} ». */
    private val offreId: Long? = savedStateHandle.get<String>(Constants.PARAM_OFFRE_ID)?.toLongOrNull()

    init {
        getOffreDetail()
    }

    fun reessayer() {
        getOffreDetail()
    }

    private fun getOffreDetail() {
        val id = offreId
        if (id == null) {
            _state.value = OffreDetailState(error = "Offre introuvable.")
            return
        }
        getOffreDetailUseCase(id).onEach { result ->
            when (result) {
                is Resource.Loading -> {
                    _state.value = OffreDetailState(isLoading = true)
                }
                is Resource.Success -> {
                    _state.value = OffreDetailState(offreDetail = result.data)
                }
                is Resource.Error -> {
                    _state.value = OffreDetailState(error = result.message ?: "Erreur inattendue")
                }
            }
        }.launchIn(viewModelScope)
    }
}
