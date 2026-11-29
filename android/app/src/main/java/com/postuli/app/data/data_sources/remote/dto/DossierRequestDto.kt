package com.postuli.app.data.data_sources.remote.dto

/** Corps de PUT /dossier : les champs modifiables du dossier (contrat d'API, section 4). */
data class DossierRequestDto(
    val cin: String?,
    val dateNaissance: String?,
    val lieuNaissance: String?,
    val telephone: String?,
    val adresse: String?,
    val bacSection: String?,
    val bacAnnee: Int?,
    val bacMoyenne: Double?,
    val licence: String?,
    val parcours: String?,
    val etablissementOrigine: String?,
    val moyL1: Double?,
    val moyL2: Double?,
    val moyL3: Double?,
    val mention: String?,
    val session: String?,
    val nbRedoublements: Int?,
    val anneeObtention: Int?,
    val domaines: List<String>,
    val typesSouhaites: List<String>,
    val villes: List<String>
)
