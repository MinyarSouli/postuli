package com.postuli.app.data.repositories

import com.postuli.app.data.data_sources.local.entities.DocumentEntity
import com.postuli.app.data.data_sources.local.entities.DossierEntity
import com.postuli.app.domain.models.Dossier
import com.postuli.app.domain.models.FichierChoisi
import com.postuli.app.domain.models.TypeDocument
import kotlinx.coroutines.flow.Flow

/**
 * Dossier unique offline-first (section 4.4), même paire interface / implémentation que OffreRepository.
 * Lecture : toujours Room. Écriture : d'abord Room (PENDING), puis SyncWorker envoie au serveur.
 * En cas de conflit, la version de l'étudiante gagne : un dossier PENDING n'est jamais écrasé par le serveur.
 */
interface DossierRepository {
    /** Le dossier du cache (null tant qu'il n'a jamais été téléchargé). */
    fun getDossier(): Flow<DossierEntity?>

    /** Les pièces du cache (sans celles que l'étudiante a supprimées). */
    fun getDocuments(): Flow<List<DocumentEntity>>

    /**
     * Relit le dossier sur le serveur si le cache a plus de 6 h ou si [forcer] est vrai, et relance l'envoi
     * de ce qui attend encore. Lance HttpException ou IOException en cas d'échec.
     */
    suspend fun rafraichirDossier(forcer: Boolean)

    /** Enregistre le dossier sur le téléphone (PENDING) et planifie son envoi. */
    suspend fun enregistrerDossier(dossier: Dossier)

    /** Nom, taille et format du fichier choisi (Uri « content:// » du sélecteur de fichiers). */
    suspend fun lireFichier(uri: String): FichierChoisi

    /** Copie le fichier dans le stockage de l'app, l'ajoute au dossier (PENDING) et planifie son envoi. */
    suspend fun ajouterDocument(type: TypeDocument, uri: String, fichier: FichierChoisi)

    /** Retire la pièce du dossier ; si le serveur l'a déjà, la suppression lui sera envoyée. */
    suspend fun supprimerDocument(type: TypeDocument)

    /** À la connexion : efface les données d'une autre étudiante et relance les envois en attente de celle-ci. */
    suspend fun preparerSession(etudiantId: Long)

    /** À la déconnexion : efface dossier, pièces et fichiers du téléphone, et annule les envois prévus. */
    suspend fun effacerDonneesLocales()
}
