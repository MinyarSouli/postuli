package com.postuli.backend.offre;

import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux offres ; les conditions et pièces demandées sont enregistrées avec elles (cascade). */
public interface OffreRepository extends JpaRepository<Offre, Long> {
}
