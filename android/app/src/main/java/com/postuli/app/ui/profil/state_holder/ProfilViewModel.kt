package com.postuli.app.ui.profil.state_holder

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.postuli.app.common.Resource
import com.postuli.app.domain.use_cases.GetEtudiantConnecteUseCase
import com.postuli.app.domain.use_cases.SeDeconnecterUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

/** Affiche l'étudiante connectée (lue sur le téléphone, donc aussi hors ligne) et gère la déconnexion. */
@HiltViewModel
class ProfilViewModel @Inject constructor(
    private val getEtudiantConnecteUseCase: GetEtudiantConnecteUseCase,
    private val seDeconnecterUseCase: SeDeconnecterUseCase
) : ViewModel() {
    private val _state = mutableStateOf(ProfilState())
    val state: State<ProfilState> = _state

    init {
        getEtudiant()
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
