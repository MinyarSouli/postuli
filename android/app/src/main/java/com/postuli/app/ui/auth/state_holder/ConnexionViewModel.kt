package com.postuli.app.ui.auth.state_holder

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.postuli.app.common.Resource
import com.postuli.app.domain.use_cases.SeConnecterUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

/** Garde le formulaire de connexion, le vérifie, puis appelle SeConnecterUseCase (style CoinListViewModel). */
@HiltViewModel
class ConnexionViewModel @Inject constructor(
    private val seConnecterUseCase: SeConnecterUseCase
) : ViewModel() {
    private val _state = mutableStateOf(ConnexionState())
    val state: State<ConnexionState> = _state

    fun onEmailChange(email: String) {
        _state.value = _state.value.copy(email = email, erreurEmail = null, error = "")
    }

    fun onMotDePasseChange(motDePasse: String) {
        _state.value = _state.value.copy(motDePasse = motDePasse, erreurMotDePasse = null, error = "")
    }

    fun seConnecter() {
        val actuel = _state.value
        if (actuel.isLoading) return
        val erreurEmail = ValidationAuth.erreurEmail(actuel.email)
        val erreurMotDePasse = ValidationAuth.erreurMotDePasse(actuel.motDePasse)
        if (erreurEmail != null || erreurMotDePasse != null) {
            _state.value = actuel.copy(erreurEmail = erreurEmail, erreurMotDePasse = erreurMotDePasse)
            return
        }
        seConnecterUseCase(actuel.email.trim(), actuel.motDePasse).onEach { result ->
            when (result) {
                is Resource.Loading -> {
                    _state.value = _state.value.copy(isLoading = true, error = "")
                }
                is Resource.Success -> {
                    _state.value = _state.value.copy(isLoading = false, estConnecte = true)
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
