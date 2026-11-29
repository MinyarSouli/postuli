package com.postuli.app.domain.models

/**
 * Moyennes annuelles lues sur un relevé de notes scanné (BF26). Une valeur est null si elle n'a pas été trouvée :
 * l'OCR ne devine jamais. L'étudiante vérifie et corrige avant de les mettre dans son dossier.
 */
data class MoyennesReleve(
    val moyL1: Double? = null,
    val moyL2: Double? = null,
    val moyL3: Double? = null
) {
    val estVide: Boolean get() = moyL1 == null && moyL2 == null && moyL3 == null
}
