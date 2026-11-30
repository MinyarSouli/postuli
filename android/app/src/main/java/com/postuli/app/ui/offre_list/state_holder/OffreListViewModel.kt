package com.postuli.app.ui.offre_list.state_holder

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.postuli.app.common.Resource
import com.postuli.app.domain.models.DemandeCandidature
import com.postuli.app.domain.models.FiltresOffres
import com.postuli.app.domain.models.OffreJugee
import com.postuli.app.domain.models.SyncStatus
import com.postuli.app.domain.models.domainesPourCandidatureGroupee
import com.postuli.app.domain.models.offresPourCandidatureGroupee
import com.postuli.app.domain.models.scoreAEnvoyer
import com.postuli.app.domain.use_cases.GetCandidaturesUseCase
import com.postuli.app.domain.use_cases.GetOffresUseCase
import com.postuli.app.domain.use_cases.ObserverReseauUseCase
import com.postuli.app.domain.use_cases.PostulerUseCase
import com.postuli.app.domain.use_cases.RafraichirOffresUseCase
import com.postuli.app.ui.reessayerAuRetourDuReseau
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
    private val rafraichirOffresUseCase: RafraichirOffresUseCase,
    private val getCandidaturesUseCase: GetCandidaturesUseCase,
    private val postulerUseCase: PostulerUseCase,
    private val observerReseauUseCase: ObserverReseauUseCase
) : ViewModel() {
    private val _state = mutableStateOf(OffreListState())
    val state: State<OffreListState> = _state

    private var observation: Job? = null
    private var rafraichissement: Job? = null

    /** Pour la candidature groupée : toutes les offres ouvertes (sans les autres filtres) et les offres déjà postulées. */
    private var offresOuvertes: List<OffreJugee> = emptyList()
    private var dejaPostulees: Set<Long> = emptySet()

    init {
        observerOffres()
        observerPourCandidatureGroupee()
        observerReseau()
        mettreAJour(forcer = false)
    }

    /** Candidature groupée confirmée pour [domaine] (BF17), avec le score du juge pour chaque offre. */
    fun postulerEnGroupe(domaine: String) {
        val offres = _state.value.candidatureGroupee[domaine].orEmpty()
        val demandes = offres.map {
            DemandeCandidature(it.offre.id, scoreAEnvoyer(it.jugement), it.jugement?.eligibilite?.statut)
        }
        postulerUseCase(demandes).onEach { result ->
            when (result) {
                is Resource.Loading -> Unit
                is Resource.Success -> {
                    val nombre = result.data ?: 0
                    _state.value = _state.value.copy(
                        messageGroupe = if (nombre == 1) {
                            "1 candidature créée : suis-la dans l'onglet Candidatures."
                        } else {
                            "$nombre candidatures créées : suis-les dans l'onglet Candidatures."
                        }
                    )
                }
                is Resource.Error -> _state.value = _state.value.copy(messageGroupe = result.message ?: "Erreur inattendue")
            }
        }.launchIn(viewModelScope)
    }

    fun effacerMessageGroupe() {
        _state.value = _state.value.copy(messageGroupe = "")
    }

    private fun observerPourCandidatureGroupee() {
        getOffresUseCase(FiltresOffres()).onEach { result ->
            offresOuvertes = result.data?.offres ?: return@onEach
            calculerCandidatureGroupee()
        }.launchIn(viewModelScope)
        getCandidaturesUseCase().onEach { result ->
            val cache = result.data ?: return@onEach
            // Une candidature refusée à sa création peut être retentée
            dejaPostulees = cache.candidatures
                .filterNot { it.syncStatus == SyncStatus.FAILED && it.serveurId == null }
                .map { it.offreId }
                .toSet()
            calculerCandidatureGroupee()
        }.launchIn(viewModelScope)
    }

    private fun calculerCandidatureGroupee() {
        val domaines = domainesPourCandidatureGroupee(offresOuvertes, dejaPostulees)
        _state.value = _state.value.copy(
            candidatureGroupee = domaines.associateWith { offresPourCandidatureGroupee(offresOuvertes, it, dejaPostulees) }
        )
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
