package com.postuli.app.ui.parametres_serveur.state_holder

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.postuli.app.common.Resource
import com.postuli.app.domain.models.AdresseServeur
import com.postuli.app.domain.use_cases.DefinirAdresseServeurUseCase
import com.postuli.app.domain.use_cases.GetAdresseServeurUseCase
import com.postuli.app.domain.use_cases.TesterServeurUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

/**
 * Paramètres serveur (correctif 04, debug) : adresse utilisée et son état, saisie à la main en secours
 * (par exemple 127.0.0.1:8080 avec un câble USB et adb reverse). La recherche automatique est faite par
 * BoutonRechercherServeur.
 */
@HiltViewModel
class ParametresServeurViewModel @Inject constructor(
    private val getAdresseServeurUseCase: GetAdresseServeurUseCase,
    private val testerServeurUseCase: TesterServeurUseCase,
    private val definirAdresseServeurUseCase: DefinirAdresseServeurUseCase
) : ViewModel() {

    private val _state = mutableStateOf(ParametresServeurState())
    val state: State<ParametresServeurState> = _state

    private var adresseActuelle: AdresseServeur? = null
    private var verification: Job? = null

    init {
        getAdresseServeurUseCase().onEach { result ->
            if (result is Resource.Success) {
                val adresse = result.data ?: return@onEach
                adresseActuelle = adresse
                _state.value = _state.value.copy(
                    adresse = adresse.texte,
                    saisie = _state.value.saisie.ifBlank { adresse.texte }
                )
                tester()
            }
        }.launchIn(viewModelScope)
    }

    /** Revérifie l'adresse utilisée (après une recherche, ou à l'ouverture de l'écran). */
    fun tester() {
        val adresse = adresseActuelle ?: return
        verification?.cancel()
        verification = testerServeurUseCase(adresse).onEach { result ->
            _state.value = _state.value.copy(repond = if (result is Resource.Success) result.data else null)
        }.launchIn(viewModelScope)
    }

    fun onSaisieChange(saisie: String) {
        _state.value = _state.value.copy(saisie = saisie, error = "", message = "")
    }

    fun enregistrer() {
        definirAdresseServeurUseCase(_state.value.saisie).onEach { result ->
            _state.value = when (result) {
                is Resource.Loading -> _state.value.copy(isLoading = true, error = "", message = "")
                is Resource.Success -> _state.value.copy(
                    isLoading = false,
                    message = "Adresse enregistrée : ${result.data?.texte}. Le serveur répond."
                )
                is Resource.Error -> _state.value.copy(isLoading = false, error = result.message ?: "Erreur inattendue")
            }
        }.launchIn(viewModelScope)
    }
}
