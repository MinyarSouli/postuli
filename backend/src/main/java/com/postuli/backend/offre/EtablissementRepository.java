package com.postuli.backend.offre;

import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux établissements. */
public interface EtablissementRepository extends JpaRepository<Etablissement, Long> {
}
