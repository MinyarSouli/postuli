package com.postuli.app.ui.auth.state_holder

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.postuli.app.common.Resource
import com.postuli.app.domain.use_cases.SInscrireUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

/** Garde le formulaire d'inscription, le vérifie, puis appelle SInscrireUseCase. */
@HiltViewModel
class InscriptionViewModel @Inject constructor(
    private val sInscrireUseCase: SInscrireUseCase
) : ViewModel() {
    private val _state = mutableStateOf(InscriptionState())
    val state: State<InscriptionState> = _state

    fun onNomChange(nom: String) {
        _state.value = _state.value.copy(nom = nom, erreurNom = null, error = "")
    }

    fun onPrenomChange(prenom: String) {
        _state.value = _state.value.copy(prenom = prenom, erreurPrenom = null, error = "")
    }

    fun onEmailChange(email: String) {
        _state.value = _state.value.copy(email = email, erreurEmail = null, error = "")
    }

    fun onMotDePasseChange(motDePasse: String) {
        _state.value = _state.value.copy(motDePasse = motDePasse, erreurMotDePasse = null, error = "")
    }

    fun onConfirmationChange(confirmation: String) {
        _state.value = _state.value.copy(confirmation = confirmation, erreurConfirmation = null, error = "")
    }

    fun sInscrire() {
        val actuel = _state.value
        if (actuel.isLoading) return
        val verifie = actuel.copy(
            erreurNom = ValidationAuth.erreurObligatoire(actuel.nom, "nom"),
            erreurPrenom = ValidationAuth.erreurObligatoire(actuel.prenom, "prénom"),
            erreurEmail = ValidationAuth.erreurEmail(actuel.email),
            erreurMotDePasse = ValidationAuth.erreurMotDePasse(actuel.motDePasse),
            erreurConfirmation = if (actuel.confirmation != actuel.motDePasse) {
                "Les deux mots de passe ne sont pas identiques."
            } else {
                null
            }
        )
        val formulaireValide = listOfNotNull(
            verifie.erreurNom, verifie.erreurPrenom, verifie.erreurEmail,
            verifie.erreurMotDePasse, verifie.erreurConfirmation
        ).isEmpty()
        if (!formulaireValide) {
            _state.value = verifie
            return
        }
        sInscrireUseCase(
            nom = actuel.nom.trim(),
            prenom = actuel.prenom.trim(),
            email = actuel.email.trim(),
            motDePasse = actuel.motDePasse
        ).onEach { result ->
            when (result) {
                is Resource.Loading -> {
                    _state.value = _state.value.copy(isLoading = true, error = "")
                }
                is Resource.Success -> {
                    _state.value = _state.value.copy(isLoading = false, estInscrit = true)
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
