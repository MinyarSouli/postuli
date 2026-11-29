package com.postuli.backend.offre;

import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux établissements. */
public interface EtablissementRepository extends JpaRepository<Etablissement, Long> {

	/** Le jeu de données du faux site ne recrée pas un établissement déjà présent. */
	boolean existsByNom(String nom);
}
