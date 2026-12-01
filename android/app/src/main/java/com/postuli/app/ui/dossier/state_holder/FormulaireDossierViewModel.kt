package com.postuli.app.ui.dossier.state_holder

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.postuli.app.common.Resource
import com.postuli.app.domain.models.ChampDossier
import com.postuli.app.domain.models.DOMAINES_DE_BASE
import com.postuli.app.domain.models.Dossier
import com.postuli.app.domain.models.FiltresOffres
import com.postuli.app.domain.models.TypeOffre
import com.postuli.app.domain.models.ValidationDossier
import com.postuli.app.domain.models.libellesDistincts
import com.postuli.app.domain.models.memeLibelle
import com.postuli.app.domain.use_cases.GetDossierUseCase
import com.postuli.app.domain.use_cases.GetOffresUseCase
import com.postuli.app.domain.use_cases.ObserverReseauUseCase
import com.postuli.app.domain.use_cases.SaveDossierUseCase
import com.postuli.app.domain.use_cases.ScannerReleveUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import java.time.LocalDate
import javax.inject.Inject

/**
 * Formulaire du dossier, partagé par les écrans Informations personnelles, Parcours et Préférences
 * (chaque écran a sa propre instance). Il charge le dossier du cache une seule fois (pour ne pas effacer la
 * saisie si le cache change), vérifie la saisie, puis enregistre avec SaveDossierUseCase (marche hors ligne).
 */
@HiltViewModel
class FormulaireDossierViewModel @Inject constructor(
    private val getDossierUseCase: GetDossierUseCase,
    private val getOffresUseCase: GetOffresUseCase,
    private val saveDossierUseCase: SaveDossierUseCase,
    private val scannerReleveUseCase: ScannerReleveUseCase,
    private val observerReseauUseCase: ObserverReseauUseCase
) : ViewModel() {
    private val _state = mutableStateOf(FormulaireDossierState())
    val state: State<FormulaireDossierState> = _state

    /** Dossier tel qu'il était à l'ouverture : les champs des autres écrans sont gardés tels quels. */
    private var dossierCharge: Dossier? = null
    private var chargement: Job? = null

    init {
        chargerDossier()
        chargerSuggestions()
        observerReseau()
    }

    fun onValeurChange(champ: ChampDossier, texte: String) {
        _state.value = _state.value.copy(
            valeurs = _state.value.valeurs + (champ to texte),
            erreurs = _state.value.erreurs - champ
        )
    }

    fun onDateNaissanceChange(date: LocalDate?) {
        _state.value = _state.value.copy(dateNaissance = date, erreurs = _state.value.erreurs - ChampDossier.DATE_NAISSANCE)
    }

    fun basculerType(type: TypeOffre) {
        val types = _state.value.typesSouhaites
        _state.value = _state.value.copy(typesSouhaites = if (type in types) types - type else types + type)
    }

    fun ajouterDomaine(domaine: String) {
        _state.value = _state.value.copy(domaines = ajouter(_state.value.domaines, domaine))
    }

    fun retirerDomaine(domaine: String) {
        _state.value = _state.value.copy(domaines = _state.value.domaines - domaine)
    }

    fun ajouterVille(ville: String) {
        _state.value = _state.value.copy(villes = ajouter(_state.value.villes, ville))
    }

    fun retirerVille(ville: String) {
        _state.value = _state.value.copy(villes = _state.value.villes - ville)
    }

    /** Scan d'un relevé (BF26) : [uri] = photo prise ou image choisie. Le résultat attend la vérification. */
    fun scannerReleve(uri: String) {
        scannerReleveUseCase(uri).onEach { result ->
            when (result) {
                is Resource.Loading -> _state.value = _state.value.copy(scanEnCours = true, erreurScan = "")
                is Resource.Success -> _state.value = _state.value.copy(scanEnCours = false, moyennesScannees = result.data)
                is Resource.Error -> _state.value = _state.value.copy(
                    scanEnCours = false,
                    erreurScan = result.message ?: "Erreur inattendue"
                )
            }
        }.launchIn(viewModelScope)
    }

    /**
     * L'étudiante a vérifié (et peut-être corrigé) les moyennes : elles remplissent les champs du formulaire.
     * Rien n'est enregistré : il faut encore toucher « Enregistrer » (BF26 : rien sans sa validation).
     * Un champ laissé vide ne remplace pas la valeur déjà saisie.
     */
    fun appliquerMoyennes(moyL1: String, moyL2: String, moyL3: String) {
        val nouvelles = listOf(ChampDossier.MOY_L1 to moyL1, ChampDossier.MOY_L2 to moyL2, ChampDossier.MOY_L3 to moyL3)
            .filter { it.second.isNotBlank() }
            .associate { (champ, texte) -> champ to texte.trim() }
        _state.value = _state.value.copy(
            valeurs = _state.value.valeurs + nouvelles,
            erreurs = _state.value.erreurs - nouvelles.keys,
            moyennesScannees = null
        )
    }

    fun fermerVerification() {
        _state.value = _state.value.copy(moyennesScannees = null, erreurScan = "")
    }

    fun enregistrer() {
        val base = dossierCharge ?: return
        val erreursSaisie = mutableMapOf<ChampDossier, String>()
        val dossier = construireDossier(base, erreursSaisie)
        // Erreurs de saisie (nombre mal tapé) d'abord, puis règles du serveur (moyenne entre 0 et 20...)
        val erreurs = ValidationDossier.erreurs(dossier) + erreursSaisie
        if (erreurs.isNotEmpty()) {
            _state.value = _state.value.copy(erreurs = erreurs, error = "Corrige les champs en rouge.")
            return
        }
        saveDossierUseCase(dossier).onEach { result ->
            when (result) {
                is Resource.Loading -> {
                    _state.value = _state.value.copy(isLoading = true, error = "")
                }
                is Resource.Success -> {
                    _state.value = _state.value.copy(isLoading = false, estEnregistre = true)
                }
                is Resource.Error -> {
                    _state.value = _state.value.copy(isLoading = false, error = result.message ?: "Erreur inattendue")
                }
            }
        }.launchIn(viewModelScope)
    }

    private fun chargerDossier() {
        chargement = getDossierUseCase().onEach { result ->
            when (result) {
                is Resource.Loading -> Unit
                is Resource.Success -> {
                    val dossier = result.data?.dossier
                    when {
                        // Déjà chargé : on ne remplace jamais la saisie en cours
                        _state.value.estCharge -> Unit
                        dossier == null -> {
                            _state.value = _state.value.copy(
                                error = "Ton dossier n'a pas encore été téléchargé : ouvre l'onglet Dossier avec Internet."
                            )
                        }
                        else -> {
                            remplirFormulaire(dossier)
                            chargement?.cancel()
                        }
                    }
                }
                is Resource.Error -> {
                    _state.value = _state.value.copy(error = result.message ?: "Erreur inattendue")
                }
            }
        }.launchIn(viewModelScope)
    }

    private fun chargerSuggestions() {
        getOffresUseCase(FiltresOffres(ouvertesUniquement = false)).onEach { result ->
            val cache = result.data ?: return@onEach
            _state.value = _state.value.copy(
                // Domaines de base + domaines des offres reçues, sans doublon d'écriture (correctif 06)
                domainesSuggeres = libellesDistincts(DOMAINES_DE_BASE + cache.domainesDisponibles),
                villesSuggerees = cache.villesDisponibles
            )
        }.launchIn(viewModelScope)
    }

    private fun remplirFormulaire(dossier: Dossier) {
        dossierCharge = dossier
        val valeurs = ChampDossier.entries
            .filter { it != ChampDossier.DATE_NAISSANCE }
            .associateWith { champ -> enTexte(champ.lire(dossier)) }
        _state.value = _state.value.copy(
            valeurs = valeurs,
            dateNaissance = dossier.dateNaissance,
            domaines = dossier.domaines,
            typesSouhaites = dossier.typesSouhaites.toSet(),
            villes = dossier.villes,
            estCharge = true,
            error = ""
        )
    }

    /** Valeur du dossier → texte du champ (13.5 → « 13,5 », null → « »). */
    private fun enTexte(valeur: Any?): String = when (valeur) {
        null -> ""
        is Double -> valeur.toString().removeSuffix(".0").replace('.', ',')
        else -> valeur.toString()
    }

    /** Texte du formulaire → dossier ; les nombres mal tapés sont notés dans [erreurs]. */
    private fun construireDossier(base: Dossier, erreurs: MutableMap<ChampDossier, String>): Dossier {
        val s = _state.value
        fun texte(champ: ChampDossier): String? = s.valeurs[champ]?.trim()?.ifBlank { null }
        fun decimal(champ: ChampDossier): Double? = texte(champ)?.let { t ->
            t.replace(',', '.').toDoubleOrNull().also { if (it == null) erreurs[champ] = "Nombre invalide (ex. 13,5)" }
        }
        fun entier(champ: ChampDossier): Int? = texte(champ)?.let { t ->
            t.toIntOrNull().also { if (it == null) erreurs[champ] = "Nombre entier attendu" }
        }
        return base.copy(
            cin = texte(ChampDossier.CIN),
            dateNaissance = s.dateNaissance,
            lieuNaissance = texte(ChampDossier.LIEU_NAISSANCE),
            telephone = texte(ChampDossier.TELEPHONE),
            adresse = texte(ChampDossier.ADRESSE),
            bacSection = texte(ChampDossier.BAC_SECTION),
            bacAnnee = entier(ChampDossier.BAC_ANNEE),
            bacMoyenne = decimal(ChampDossier.BAC_MOYENNE),
            licence = texte(ChampDossier.LICENCE),
            parcours = texte(ChampDossier.PARCOURS),
            etablissementOrigine = texte(ChampDossier.ETABLISSEMENT_ORIGINE),
            moyL1 = decimal(ChampDossier.MOY_L1),
            moyL2 = decimal(ChampDossier.MOY_L2),
            moyL3 = decimal(ChampDossier.MOY_L3),
            mention = texte(ChampDossier.MENTION),
            session = texte(ChampDossier.SESSION),
            nbRedoublements = entier(ChampDossier.NB_REDOUBLEMENTS),
            anneeObtention = entier(ChampDossier.ANNEE_OBTENTION),
            domaines = s.domaines,
            typesSouhaites = TypeOffre.entries.filter { it in s.typesSouhaites },
            villes = s.villes
        )
    }

    /** Ajoute une valeur à la liste, sans doublon (majuscules ignorées) et sans valeur vide. */
    private fun ajouter(liste: List<String>, valeur: String): List<String> {
        val propre = valeur.trim()
        if (propre.isEmpty() || liste.any { memeLibelle(it, propre) }) return liste
        return liste + propre
    }

    /** Suit le réseau du téléphone pour le bandeau « Hors ligne : enregistré sur le téléphone ». */
    private fun observerReseau() {
        observerReseauUseCase().onEach { result ->
            val connecte = result.data ?: return@onEach
            _state.value = _state.value.copy(reseauDisponible = connecte)
        }.launchIn(viewModelScope)
    }
}
