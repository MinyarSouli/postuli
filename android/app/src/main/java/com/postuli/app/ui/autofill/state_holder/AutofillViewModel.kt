package com.postuli.app.ui.autofill.state_holder

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.postuli.app.common.Constants
import com.postuli.app.common.Resource
import com.postuli.app.domain.models.StatutCandidature
import com.postuli.app.domain.use_cases.ChangerStatutCandidatureUseCase
import com.postuli.app.domain.use_cases.EnvoyerAutomatiquementUseCase
import com.postuli.app.domain.use_cases.GetCandidaturesUseCase
import com.postuli.app.domain.use_cases.GetFormulaireAutofillUseCase
import com.postuli.app.domain.use_cases.ObserverReseauUseCase
import com.postuli.app.domain.models.numeroDossierDepuisUrl
import com.postuli.app.ui.reessayerAuRetourDuReseau
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

/**
 * Remplissage du formulaire officiel pour l'offre de la route (BF24, BF25) :
 * charge le formulaire et les valeurs du dossier, suit la candidature, et propose soit « J'ai envoyé ma
 * candidature » (vrais sites : l'étudiante envoie elle-même), soit l'envoi automatique (faux site seulement).
 */
@HiltViewModel
class AutofillViewModel @Inject constructor(
    private val getFormulaireAutofillUseCase: GetFormulaireAutofillUseCase,
    private val envoyerAutomatiquementUseCase: EnvoyerAutomatiquementUseCase,
    private val changerStatutCandidatureUseCase: ChangerStatutCandidatureUseCase,
    getCandidaturesUseCase: GetCandidaturesUseCase,
    savedStateHandle: SavedStateHandle,
    private val observerReseauUseCase: ObserverReseauUseCase
) : ViewModel() {
    private val _state = mutableStateOf(AutofillState())
    val state: State<AutofillState> = _state

    private val offreId: Long? = savedStateHandle.get<String>(Constants.PARAM_OFFRE_ID)?.toLongOrNull()

    init {
        chargerFormulaire()
        observerReseau()
        getCandidaturesUseCase().onEach { result ->
            val cache = result.data ?: return@onEach
            _state.value = _state.value.copy(candidature = cache.candidatures.firstOrNull { it.offreId == offreId })
        }.launchIn(viewModelScope)
    }

    fun reessayer() {
        chargerFormulaire()
    }

    /** Résultat du script de pré-remplissage, renvoyé par la WebView. */
    fun onChampsRemplis(nombre: Int) {
        // La page de confirmation (après l'envoi) n'a plus de champs : on garde le nombre du formulaire
        if (nombre > 0 || _state.value.champsRemplis == null) {
            _state.value = _state.value.copy(champsRemplis = nombre)
        }
    }

    fun envoyerAutomatiquement() {
        val id = offreId ?: return
        lancer(envoyerAutomatiquementUseCase(id))
    }

    /** Chaque page chargée : sur la page de confirmation du site, le numéro de dossier est gardé (correctif 07). */
    fun onPageChargee(url: String?) {
        val numero = numeroDossierDepuisUrl(url) ?: return
        _state.value = _state.value.copy(numeroDossierLu = numero)
    }

    /**
     * L'étudiante a envoyé elle-même le formulaire affiché : A_ENVOYER → ENVOYEE_DECLAREE, avec le numéro de dossier
     * s'il a été lu sur la confirmation (la décision de l'établissement pourra alors être recopiée).
     */
    fun declarerEnvoi() {
        val id = offreId ?: return
        lancer(changerStatutCandidatureUseCase(id, StatutCandidature.ENVOYEE_DECLAREE, _state.value.numeroDossierLu))
    }

    private fun chargerFormulaire() {
        val id = offreId
        if (id == null) {
            _state.value = AutofillState(error = "Offre introuvable.")
            return
        }
        getFormulaireAutofillUseCase(id).onEach { result ->
            when (result) {
                is Resource.Loading -> _state.value = _state.value.copy(isLoading = true, error = "")
                is Resource.Success -> _state.value = _state.value.copy(formulaire = result.data, isLoading = false)
                is Resource.Error -> _state.value = _state.value.copy(isLoading = false, error = result.message ?: "Erreur inattendue")
            }
        }.launchIn(viewModelScope)
    }

    private fun lancer(action: Flow<Resource<Unit>>) {
        action.onEach { result ->
            when (result) {
                is Resource.Loading -> _state.value = _state.value.copy(envoiEnCours = true, message = "")
                is Resource.Success -> _state.value = _state.value.copy(envoiEnCours = false, termine = true)
                is Resource.Error -> _state.value = _state.value.copy(
                    envoiEnCours = false,
                    message = result.message ?: "Erreur inattendue"
                )
            }
        }.launchIn(viewModelScope)
    }

    /** Suit le réseau : bandeau « Hors ligne » sans réseau, nouvel essai de la mise à jour ratée à son retour. */
    private fun observerReseau() {
        observerReseauUseCase().onEach { result ->
            val connecte = result.data ?: return@onEach
            val avant = _state.value.reseauDisponible
            _state.value = _state.value.copy(reseauDisponible = connecte)
            if (reessayerAuRetourDuReseau(avant, connecte, _state.value.error)) reessayer()
        }.launchIn(viewModelScope)
    }
}
