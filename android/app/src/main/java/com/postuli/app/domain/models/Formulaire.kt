package com.postuli.app.domain.models

import java.math.BigDecimal
import java.net.URI

/**
 * Le formulaire de candidature d'un établissement (BF24) et la correspondance de ses champs avec le dossier,
 * donnés par GET /autofill/offres/{offreId}. envoiAutomatique n'est vrai que pour le faux site (BF25).
 */
data class FormulaireAutofill(
    val siteId: Long,
    val url: String,
    val envoiAutomatique: Boolean,
    val champs: List<CorrespondanceChamp>
)

/** Formulaire prêt à pré-remplir : l'adresse à ouvrir dans la WebView et les valeurs tirées du dossier. */
data class FormulairePret(val formulaire: FormulaireAutofill, val valeurs: Map<String, String>)

/** Un champ du formulaire (attribut name) et le champ du dossier qui le remplit (nom JSON de GET /dossier). */
data class CorrespondanceChamp(val champSite: String, val champDossier: String)

/**
 * Valeurs à mettre dans le formulaire : mêmes règles que le serveur (ValeursDossier) — date « yyyy-MM-dd »,
 * nombre avec un point (« 13.5 », « 14 »), champ vide ou inconnu non rempli ; nom, prénom et email viennent du compte.
 */
fun valeursPourFormulaire(formulaire: FormulaireAutofill, dossier: Dossier, etudiant: Etudiant): Map<String, String> {
    val valeurs = linkedMapOf<String, String>()
    formulaire.champs.forEach { champ ->
        val valeur = when (champ.champDossier) {
            "nom" -> etudiant.nom
            "prenom" -> etudiant.prenom
            "email" -> etudiant.email
            else -> ChampDossier.entries.firstOrNull { it.nomJson == champ.champDossier }?.lire?.invoke(dossier)
        }
        val texte = when (valeur) {
            null -> null
            is Double -> BigDecimal.valueOf(valeur).stripTrailingZeros().toPlainString()
            else -> valeur.toString()
        }
        if (!texte.isNullOrBlank()) valeurs[champ.champSite] = texte
    }
    return valeurs
}

/**
 * Le serveur donne les adresses du faux site avec « localhost » (vu depuis le PC). Sur le téléphone, localhost est
 * le téléphone lui-même : on met à la place l'hôte et le port de l'API utilisés en ce moment, seulement dans ce cas.
 */
fun adresseJoignable(url: String, baseUrl: String): String {
    val adresse = runCatching { URI(url) }.getOrNull() ?: return url
    if (adresse.host != "localhost" && adresse.host != "127.0.0.1") return url
    val base = runCatching { URI(baseUrl) }.getOrNull() ?: return url
    return URI(base.scheme, adresse.userInfo, base.host, base.port, adresse.path, adresse.query, adresse.fragment).toString()
}
