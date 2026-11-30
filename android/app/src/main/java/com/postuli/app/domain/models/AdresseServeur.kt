package com.postuli.app.domain.models

import java.net.URI

/**
 * Adresse du serveur Postuli sur le réseau local, ex. 192.168.1.111:8080 (correctif 04).
 * En debug, l'app la trouve toute seule (mDNS, puis balayage du sous-réseau) ; on peut aussi la saisir à la main
 * (Paramètres serveur), par exemple 127.0.0.1:8080 avec un câble USB et « adb reverse tcp:8080 tcp:8080 ».
 */
data class AdresseServeur(val hote: String, val port: Int = PORT_PAR_DEFAUT) {

    /** « 192.168.1.111:8080 » : affichée à l'étudiante et enregistrée dans DataStore. */
    val texte: String get() = "$hote:$port"

    /** Base de l'API pour Retrofit, ex. http://192.168.1.111:8080/api/v1/ */
    val urlApi: String get() = "http://$hote:$port/api/v1/"

    companion object {
        const val PORT_PAR_DEFAUT = 8080

        private val IPV4 = Regex("""^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$""")
        private val NOM_HOTE = Regex("""^[a-zA-Z0-9]([a-zA-Z0-9-]*[a-zA-Z0-9])?(\.[a-zA-Z0-9]([a-zA-Z0-9-]*[a-zA-Z0-9])?)*$""")

        /**
         * Lit une adresse saisie : « 192.168.1.111 » (port 8080 par défaut), « 192.168.1.111:8080 »,
         * « http://192.168.1.111:8080/... ». Renvoie null si l'hôte ou le port n'est pas valable.
         */
        fun lire(saisie: String): AdresseServeur? {
            val texte = saisie.trim().removePrefix("http://").removePrefix("https://").substringBefore('/')
            if (texte.isEmpty()) return null
            val hote = texte.substringBeforeLast(':', texte)
            val port = if (texte.contains(':')) texte.substringAfterLast(':').toIntOrNull() ?: return null else PORT_PAR_DEFAUT
            if (port !in 1..65535 || !hoteValable(hote)) return null
            return AdresseServeur(hote, port)
        }

        /** Hôte et port d'une URL complète (Constants.BASE_URL), ou null. */
        fun depuisUrl(url: String): AdresseServeur? {
            val adresse = runCatching { URI(url) }.getOrNull() ?: return null
            val hote = adresse.host ?: return null
            return AdresseServeur(hote, if (adresse.port > 0) adresse.port else PORT_PAR_DEFAUT)
        }

        private fun hoteValable(hote: String): Boolean {
            val ipv4 = IPV4.matchEntire(hote)
            if (ipv4 != null) return ipv4.groupValues.drop(1).all { (it.toIntOrNull() ?: 256) in 0..255 }
            // Un texte fait seulement de chiffres et de points doit être une IPv4 complète (« 192.168.1 » refusé)
            if (hote.all { it.isDigit() || it == '.' }) return false
            return hote.length <= 253 && NOM_HOTE.matches(hote)
        }
    }
}

/**
 * Les adresses à sonder sur le sous-réseau d'une adresse du téléphone (x.x.x.1 à x.x.x.254), sans le téléphone
 * lui-même. Le réseau d'une box ou d'un partage de connexion est presque toujours un /24.
 */
fun adressesDuSousReseau(ipTelephone: String): List<String> {
    val octets = ipTelephone.split('.')
    if (octets.size != 4 || octets.any { (it.toIntOrNull() ?: -1) !in 0..255 }) return emptyList()
    val prefixe = octets.take(3).joinToString(".")
    return (1..254).map { "$prefixe.$it" }.filter { it != ipTelephone }
}
