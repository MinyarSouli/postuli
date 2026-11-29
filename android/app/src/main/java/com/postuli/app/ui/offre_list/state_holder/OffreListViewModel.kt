package com.postuli.app.ui.offre_list.state_holder

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.postuli.app.common.Resource
import com.postuli.app.domain.models.FiltresOffres
import com.postuli.app.domain.use_cases.GetOffresUseCase
import com.postuli.app.domain.use_cases.RafraichirOffresUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

/**
 * Liste des offres offline-first (comme CoinListViewModel) : deux tâches indépendantes.
 * - observation : lit le cache Room avec les filtres (aucun réseau, donc changer un filtre marche hors ligne) ;
 * - rafraîchissement : demande au serveur de remettre le cache à jour (au démarrage si le cache a plus de 6 h,
 *   ou tout de suite quand l'étudiante tire la liste vers le bas).
 */
@HiltViewModel
class OffreListViewModel @Inject constructor(
    private val getOffresUseCase: GetOffresUseCase,
    private val rafraichirOffresUseCase: RafraichirOffresUseCase
) : ViewModel() {
    private val _state = mutableStateOf(OffreListState())
    val state: State<OffreListState> = _state

    private var observation: Job? = null
    private var rafraichissement: Job? = null

    init {
        observerOffres()
        mettreAJour(forcer = false)
    }

    fun onFiltresChange(filtres: FiltresOffres) {
        if (filtres == _state.value.filtres) return
        _state.value = _state.value.copy(filtres = filtres)
        observerOffres()
    }

    /** Revient aux filtres par défaut (offres ouvertes seulement). */
    fun effacerFiltres() {
        onFiltresChange(FiltresOffres())
    }

    /** Tirage vers le bas, bouton « Réessayer » ou bandeau « Hors ligne » : on demande toujours au serveur. */
    fun rafraichir() {
        mettreAJour(forcer = true)
    }

    private fun observerOffres() {
        observation?.cancel()
        observation = getOffresUseCase(_state.value.filtres).onEach { result ->
            when (result) {
                is Resource.Loading -> Unit
                is Resource.Success -> {
                    val cache = result.data ?: return@onEach
                    _state.value = _state.value.copy(
                        offres = cache.offres,
                        domainesDisponibles = cache.domainesDisponibles,
                        villesDisponibles = cache.villesDisponibles,
                        misAJourLe = cache.misAJourLe,
                        cacheLu = true
                    )
                }
                is Resource.Error -> {
                    _state.value = _state.value.copy(
                        error = result.message ?: "Erreur inattendue",
                        cacheLu = true
                    )
                }
            }
        }.launchIn(viewModelScope)
    }

    private fun mettreAJour(forcer: Boolean) {
        // Une mise à jour à la fois : un second tirage pendant la première ne relance rien
        if (rafraichissement?.isActive == true) return
        rafraichissement = rafraichirOffresUseCase(forcer).onEach { result ->
            when (result) {
                is Resource.Loading -> {
                    _state.value = _state.value.copy(isLoading = true)
                }
                is Resource.Success -> {
                    // Les nouvelles offres arrivent par l'observation de Room, pas ici
                    _state.value = _state.value.copy(isLoading = false, error = "")
                }
                is Resource.Error -> {
                    // Le cache reste affiché ; l'écran montre « Hors ligne » (ou l'erreur si le cache est vide)
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = result.message ?: "Erreur inattendue"
                    )
                }
            }
        }.launchIn(viewModelScope)
    }
}
