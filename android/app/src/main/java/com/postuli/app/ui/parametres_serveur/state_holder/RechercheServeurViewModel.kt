package com.postuli.app.ui.parametres_serveur.state_holder

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.postuli.app.common.Resource
import com.postuli.app.domain.use_cases.RechercherServeurUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

/** Bouton « Rechercher le serveur » affiché sous « Impossible de joindre le serveur » (correctif 04, debug). */
@HiltViewModel
class RechercheServeurViewModel @Inject constructor(
    private val rechercherServeurUseCase: RechercherServeurUseCase
) : ViewModel() {

    private val _state = mutableStateOf(RechercheServeurState())
    val state: State<RechercheServeurState> = _state

    fun rechercher() {
        if (_state.value.isLoading) return
        rechercherServeurUseCase().onEach { result ->
            _state.value = when (result) {
                is Resource.Loading -> RechercheServeurState(isLoading = true)
                is Resource.Success -> RechercheServeurState(
                    message = "Serveur trouvé : ${result.data?.texte}.",
                    trouve = true
                )
                is Resource.Error -> RechercheServeurState(error = result.message ?: "Serveur introuvable.")
            }
        }.launchIn(viewModelScope)
    }

    /** L'écran a réessayé après la découverte : on ne le refait pas à chaque recomposition. */
    fun trouveTraite() {
        _state.value = _state.value.copy(trouve = false)
    }
}
