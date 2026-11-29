package com.postuli.app.domain.models

/**
 * Indicateur de complétude du dossier (BF7), calculé sur le téléphone avec les mêmes règles que le serveur :
 * 18 champs + 7 pièces obligatoires (la lettre est facultative, les préférences ne comptent pas),
 * pourcentage arrondi vers le bas (100 % seulement si tout est rempli).
 * Calculé ici pour rester juste hors ligne, juste après une modification.
 */
data class Completude(
    val pourcentage: Int,
    val champsManquants: List<ChampDossier>,
    val piecesManquantes: List<TypeDocument>
) {
    val estComplet: Boolean get() = champsManquants.isEmpty() && piecesManquantes.isEmpty()

    companion object {
        fun calculer(dossier: Dossier, documents: List<Document>): Completude {
            val champsManquants = ChampDossier.entries.filter { !it.estRempli(dossier) }
            // Une pièce refusée par le serveur ne compte pas ; une pièce en attente d'envoi compte
            val presentes = documents.filter { it.syncStatus != SyncStatus.FAILED }.map { it.type }.toSet()
            val obligatoires = TypeDocument.entries.filter { it.obligatoire }
            val piecesManquantes = obligatoires.filter { it !in presentes }

            val total = ChampDossier.entries.size + obligatoires.size
            val remplis = total - champsManquants.size - piecesManquantes.size
            return Completude(remplis * 100 / total, champsManquants, piecesManquantes)
        }
    }
}
