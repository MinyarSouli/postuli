package com.postuli.app.ui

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

/**
 * ViewModel de MainActivity : surveille la session pendant toute la vie de l'app.
 * Quand elle disparaît (déconnexion, ou jeton refusé par le serveur), MainActivity revient à la connexion.
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    private val getEtudiantConnecteUseCase: GetEtudiantConnecteUseCase
) : ViewModel() {
    /** null tant que la session n'a pas été lue ; puis true (connectée) ou false. */
    private val _estConnecte = mutableStateOf<Boolean?>(null)
    val estConnecte: State<Boolean?> = _estConnecte

    init {
        getEtudiantConnecteUseCase().onEach { result ->
            if (result is Resource.Success) {
                _estConnecte.value = result.data != null
            }
        }.launchIn(viewModelScope)
    }
}
