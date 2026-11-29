package com.postuli.app.data.data_sources.local

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.postuli.app.domain.models.FichierChoisi
import com.postuli.app.domain.models.FormatFichier
import com.postuli.app.domain.models.TypeDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.UUID

/**
 * Copie des pièces du dossier dans le stockage PRIVÉ de l'app (filesDir/documents/) :
 * les autres applications n'y ont pas accès, et le fichier reste disponible pour SyncWorker
 * même si l'original est déplacé ou supprimé.
 * Le fichier choisi arrive sous forme d'Uri « content:// » (sélecteur de fichiers Android).
 */
class StockageDocuments(private val context: Context) {

    private val dossierDocuments: File
        get() = File(context.filesDir, "documents").apply { mkdirs() }

    /** Nom, taille et format (lu dans les premiers octets) du fichier choisi. */
    suspend fun lireFichier(uri: String): FichierChoisi = withContext(Dispatchers.IO) {
        val contenu = Uri.parse(uri)
        var nom = "document"
        var taille = -1L
        context.contentResolver.query(contenu, null, null, null, null)?.use { curseur ->
            if (curseur.moveToFirst()) {
                val colonneNom = curseur.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val colonneTaille = curseur.getColumnIndex(OpenableColumns.SIZE)
                if (colonneNom >= 0 && !curseur.isNull(colonneNom)) nom = curseur.getString(colonneNom)
                if (colonneTaille >= 0 && !curseur.isNull(colonneTaille)) taille = curseur.getLong(colonneTaille)
            }
        }
        val debut = context.contentResolver.openInputStream(contenu)?.use { entree ->
            val octets = lireDebut(entree)
            // Taille non fournie par l'application d'origine : on la mesure en lisant la suite du fichier
            if (taille < 0) taille = octets.size + compterOctets(entree)
            octets
        } ?: throw IOException("Fichier illisible")
        FichierChoisi(nom = nom, taille = taille, format = FormatFichier.detecter(debut))
    }

    /** Copie le fichier dans le stockage de l'app sous un nom unique ; renvoie le chemin de la copie. */
    suspend fun copier(uri: String, type: TypeDocument, format: FormatFichier): File = withContext(Dispatchers.IO) {
        val copie = File(dossierDocuments, "${type.name}-${UUID.randomUUID()}.${format.extension}")
        val entree = context.contentResolver.openInputStream(Uri.parse(uri)) ?: throw IOException("Fichier illisible")
        entree.use { source -> copie.outputStream().use { destination -> source.copyTo(destination) } }
        copie
    }

    /** Efface une copie (pièce remplacée ou supprimée) ; ne fait rien si le chemin est vide. */
    suspend fun effacer(chemin: String?) = withContext(Dispatchers.IO) {
        if (chemin != null) File(chemin).delete()
    }

    /** Premiers octets d'un fichier (InputStream.readNBytes n'existe qu'à partir d'Android 13). */
    private fun lireDebut(entree: InputStream): ByteArray {
        val debut = ByteArray(FormatFichier.TAILLE_SIGNATURE)
        var lus = 0
        while (lus < debut.size) {
            val n = entree.read(debut, lus, debut.size - lus)
            if (n < 0) break
            lus += n
        }
        return debut.copyOf(lus)
    }

    private fun compterOctets(entree: InputStream): Long {
        val tampon = ByteArray(8 * 1024)
        var total = 0L
        while (true) {
            val n = entree.read(tampon)
            if (n < 0) return total
            total += n
        }
    }

    /** Efface toutes les copies (déconnexion). */
    suspend fun effacerTout() = withContext(Dispatchers.IO) {
        dossierDocuments.deleteRecursively()
    }
}
