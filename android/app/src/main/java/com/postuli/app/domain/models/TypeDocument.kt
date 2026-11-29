package com.postuli.app.domain.models

/**
 * Les pièces du dossier (BF5), avec les mêmes règles que le serveur :
 * CIN en PDF, JPEG ou PNG ; photo en JPEG ou PNG ; les autres en PDF. Toutes obligatoires sauf la lettre.
 */
enum class TypeDocument(
    val libelle: String,
    val formats: Set<FormatFichier>,
    val obligatoire: Boolean = true
) {
    CIN("Carte d'identité (CIN)", setOf(FormatFichier.PDF, FormatFichier.JPEG, FormatFichier.PNG)),
    RELEVE_L1("Relevé de notes L1", setOf(FormatFichier.PDF)),
    RELEVE_L2("Relevé de notes L2", setOf(FormatFichier.PDF)),
    RELEVE_L3("Relevé de notes L3", setOf(FormatFichier.PDF)),
    DIPLOME("Diplôme ou attestation", setOf(FormatFichier.PDF)),
    CV("CV", setOf(FormatFichier.PDF)),
    PHOTO("Photo d'identité", setOf(FormatFichier.JPEG, FormatFichier.PNG)),
    LETTRE("Lettre de motivation", setOf(FormatFichier.PDF), obligatoire = false);

    /** Texte des formats acceptés, ex. « PDF, JPEG ou PNG ». */
    val formatsAcceptes: String
        get() {
            val noms = formats.map { it.name }
            return if (noms.size == 1) noms.first() else noms.dropLast(1).joinToString(", ") + " ou " + noms.last()
        }

    companion object {
        /** Taille maximale d'une pièce : 5 Mo (même limite que le serveur). */
        const val TAILLE_MAX_OCTETS = 5L * 1024 * 1024

        /** Le type correspondant au code reçu de l'API, ou null s'il est inconnu. */
        fun depuis(code: String?): TypeDocument? = entries.firstOrNull { it.name == code }
    }
}
