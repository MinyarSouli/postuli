package com.postuli.app.ui.dossier.state_holder

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.postuli.app.common.Resource
import com.postuli.app.domain.use_cases.GetDossierUseCase
import com.postuli.app.domain.use_cases.ObserverReseauUseCase
import com.postuli.app.domain.use_cases.RafraichirDossierUseCase
import com.postuli.app.ui.reessayerAuRetourDuReseau
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

/**
 * Onglet Dossier offline-first (comme OffreListViewModel) : on observe Room, et on relit le serveur
 * si le cache a plus de 6 h ou si l'étudiante tire l'écran vers le bas.
 */
@HiltViewModel
class DossierViewModel @Inject constructor(
    private val getDossierUseCase: GetDossierUseCase,
    private val rafraichirDossierUseCase: RafraichirDossierUseCase,
    private val observerReseauUseCase: ObserverReseauUseCase
) : ViewModel() {
    private val _state = mutableStateOf(DossierState())
    val state: State<DossierState> = _state

    private var rafraichissement: Job? = null

    init {
        observerDossier()
        observerReseau()
        mettreAJour(forcer = false)
    }

    /** Tirage vers le bas, « Réessayer » ou bandeau « Hors ligne ». */
    fun rafraichir() {
        mettreAJour(forcer = true)
    }

    private fun observerDossier() {
        getDossierUseCase().onEach { result ->
            when (result) {
                is Resource.Loading -> Unit
                is Resource.Success -> {
                    _state.value = _state.value.copy(dossierComplet = result.data, cacheLu = true)
                }
                is Resource.Error -> {
                    _state.value = _state.value.copy(error = result.message ?: "Erreur inattendue", cacheLu = true)
                }
            }
        }.launchIn(viewModelScope)
    }

    private fun mettreAJour(forcer: Boolean) {
        if (rafraichissement?.isActive == true) return
        rafraichissement = rafraichirDossierUseCase(forcer).onEach { result ->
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
