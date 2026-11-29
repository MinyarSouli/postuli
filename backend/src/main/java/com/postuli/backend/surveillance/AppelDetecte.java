package com.postuli.backend.surveillance;

import java.time.LocalDate;

/**
 * Un appel à candidature repéré sur une page surveillée (avant d'en faire une offre A_VALIDER).
 * Seul le titre est sûr ; lien, date limite et domaine sont trouvés quand la page les donne, sinon null.
 */
public record AppelDetecte(String titre, String lien, LocalDate dateLimite, String domaine, String texte) {
}
