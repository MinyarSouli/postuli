package com.postuli.app.ui

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.postuli.app.common.Constants
import com.postuli.app.common.Resource
import com.postuli.app.domain.use_cases.GetEtudiantConnecteUseCase
import com.postuli.app.domain.use_cases.ObserverReseauUseCase
import com.postuli.app.domain.use_cases.RafraichirCandidaturesUseCase
import com.postuli.app.domain.use_cases.VerifierNouvellesOffresUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

/**
 * ViewModel de MainActivity : surveille la session pendant toute la vie de l'app.
 * Quand elle disparaît (déconnexion, ou jeton refusé par le serveur), MainActivity revient à la connexion.
 * Correctif 03 : vérifie aussi les nouvelles offres toutes les 30 secondes tant que l'app est visible ;
 * correctif 06 : et le statut des candidatures (décisions des établissements).
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    private val getEtudiantConnecteUseCase: GetEtudiantConnecteUseCase,
    private val observerReseauUseCase: ObserverReseauUseCase,
    private val verifierNouvellesOffresUseCase: VerifierNouvellesOffresUseCase,
    private val rafraichirCandidaturesUseCase: RafraichirCandidaturesUseCase
) : ViewModel() {
    /** null tant que la session n'a pas été lue ; puis true (connectée) ou false. */
    private val _estConnecte = mutableStateOf<Boolean?>(null)
    val estConnecte: State<Boolean?> = _estConnecte

    /** Réseau du téléphone : sans réseau, la boucle ne fait aucune requête. */
    private var reseauDisponible = true

    init {
        getEtudiantConnecteUseCase().onEach { result ->
            if (result is Resource.Success) {
                _estConnecte.value = result.data != null
            }
        }.launchIn(viewModelScope)
        observerReseauUseCase().onEach { result ->
            if (result is Resource.Success) reseauDisponible = result.data ?: true
        }.launchIn(viewModelScope)
    }

    /**
     * Vérification au premier plan : une vérification, puis une pause de 30 s, sans fin. Lancée par MainActivity
     * avec repeatOnLifecycle(STARTED) : annulée quand l'app n'est plus visible, relancée à son retour.
     * Rien n'est demandé au serveur sans session ou sans réseau ; une erreur réseau attend simplement le tour suivant.
     */
    suspend fun verifierEnBoucle() {
        while (true) {
            if (_estConnecte.value == true && reseauDisponible) {
                verifierNouvellesOffresUseCase().last()
                // Correctif 06 : statuts des candidatures relus (décision de l'établissement → notification)
                rafraichirCandidaturesUseCase(forcer = true).last()
            }
            delay(Constants.INTERVALLE_VERIFICATION_PREMIER_PLAN_MS)
        }
    }
}
