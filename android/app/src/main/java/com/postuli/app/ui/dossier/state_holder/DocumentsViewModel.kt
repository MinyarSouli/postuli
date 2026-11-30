package com.postuli.app.ui.dossier.state_holder

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.postuli.app.common.Resource
import com.postuli.app.domain.models.TypeDocument
import com.postuli.app.domain.use_cases.AjouterDocumentUseCase
import com.postuli.app.domain.use_cases.GetDossierUseCase
import com.postuli.app.domain.use_cases.ObserverReseauUseCase
import com.postuli.app.domain.use_cases.SupprimerDocumentUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

/** Pièces du dossier (BF5) : observe le cache, ajoute ou remplace un fichier, supprime une pièce. */
@HiltViewModel
class DocumentsViewModel @Inject constructor(
    private val getDossierUseCase: GetDossierUseCase,
    private val ajouterDocumentUseCase: AjouterDocumentUseCase,
    private val supprimerDocumentUseCase: SupprimerDocumentUseCase,
    private val observerReseauUseCase: ObserverReseauUseCase
) : ViewModel() {
    private val _state = mutableStateOf(DocumentsState())
    val state: State<DocumentsState> = _state

    init {
        observerReseau()
        getDossierUseCase().onEach { result ->
            when (result) {
                is Resource.Loading -> Unit
                is Resource.Success -> {
                    val complet = result.data
                    _state.value = _state.value.copy(
                        documents = complet?.documents.orEmpty().associateBy { it.type },
                        dossierDisponible = complet?.dossier != null,
                        cacheLu = true
                    )
                }
                is Resource.Error -> {
                    _state.value = _state.value.copy(error = result.message ?: "Erreur inattendue", cacheLu = true)
                }
            }
        }.launchIn(viewModelScope)
    }

    /** [uri] : fichier choisi dans le sélecteur de fichiers Android. */
    fun ajouter(type: TypeDocument, uri: String) {
        lancer(type, ajouterDocumentUseCase(type, uri))
    }

    fun supprimer(type: TypeDocument) {
        lancer(type, supprimerDocumentUseCase(type))
    }

    fun effacerErreur() {
        _state.value = _state.value.copy(error = "")
    }

    private fun lancer(type: TypeDocument, action: Flow<Resource<Unit>>) {
        action.onEach { result ->
            when (result) {
                is Resource.Loading -> {
                    _state.value = _state.value.copy(typeEnCours = type, error = "")
                }
                is Resource.Success -> {
                    // La carte se met à jour toute seule : Room réémet les pièces
                    _state.value = _state.value.copy(typeEnCours = null)
                }
                is Resource.Error -> {
                    _state.value = _state.value.copy(typeEnCours = null, error = result.message ?: "Erreur inattendue")
                }
            }
        }.launchIn(viewModelScope)
    }

    /** Suit le réseau du téléphone pour le bandeau « Hors ligne : enregistré sur le téléphone ». */
    private fun observerReseau() {
        observerReseauUseCase().onEach { result ->
            val connecte = result.data ?: return@onEach
            _state.value = _state.value.copy(reseauDisponible = connecte)
        }.launchIn(viewModelScope)
    }
}
