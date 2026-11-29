package com.postuli.app.ui.splash.state_holder

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.postuli.app.common.Resource
import com.postuli.app.domain.use_cases.GetEtudiantConnecteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

/** Lit la session enregistrée pendant que le logo s'affiche, pour choisir entre Connexion et Offres. */
@HiltViewModel
class SplashViewModel @Inject constructor(
    private val getEtudiantConnecteUseCase: GetEtudiantConnecteUseCase
) : ViewModel() {
    private val _state = mutableStateOf(SplashState())
    val state: State<SplashState> = _state

    init {
        lireSession()
    }

    private fun lireSession() {
        getEtudiantConnecteUseCase().onEach { result ->
            when (result) {
                is Resource.Loading -> Unit
                is Resource.Success -> {
                    _state.value = SplashState(estConnecte = result.data != null)
                }
                is Resource.Error -> {
                    // Session illisible : on repasse par la connexion
                    _state.value = SplashState(estConnecte = false)
                }
            }
        }.launchIn(viewModelScope)
    }
}
