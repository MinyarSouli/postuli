package com.postuli.app.ui.autofill.ui_elements

/**
 * Script JavaScript injecté dans la page du formulaire (BF24) : pour chaque champ (attribut name, ou id), il met la
 * valeur du dossier et prévient la page (événements input et change), comme si l'étudiante l'avait tapée.
 * Les listes déroulantes ne sont pas touchées (l'appel est déjà choisi par l'adresse). Il renvoie le nombre de
 * champs remplis. Les valeurs sont écrites en texte JavaScript sûr (jsonChaine) : une apostrophe ou une balise
 * dans le dossier ne peut pas casser ni détourner le script.
 */
fun scriptRemplissage(valeurs: Map<String, String>): String {
    val objet = valeurs.entries.joinToString(",", "{", "}") { (champ, valeur) -> "${jsonChaine(champ)}:${jsonChaine(valeur)}" }
    return """
        (function(v){
          var n = 0;
          for (var k in v) {
            var e = document.getElementsByName(k)[0] || document.getElementById(k);
            if (e && e.tagName !== 'SELECT') {
              e.value = v[k];
              e.dispatchEvent(new Event('input', {bubbles: true}));
              e.dispatchEvent(new Event('change', {bubbles: true}));
              n++;
            }
          }
          return n;
        })($objet);
    """.trimIndent()
}

/** Texte entre guillemets, avec les caractères spéciaux échappés (guillemets, \, retours à la ligne, < > &). */
fun jsonChaine(texte: String): String = buildString {
    append('"')
    texte.forEach { caractere ->
        when (caractere) {
            '"' -> append("\\\"")
            '\\' -> append("\\\\")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            '<', '>', '&', ' ', ' ' -> append("\\u%04x".format(caractere.code))
            else -> if (caractere.code < 0x20) append("\\u%04x".format(caractere.code)) else append(caractere)
        }
    }
    append('"')
}
