package com.postuli.backend.dossier;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux dossiers ; chaque étudiante n'en a qu'un, retrouvé par son identifiant. */
public interface DossierRepository extends JpaRepository<Dossier, Long> {

	Optional<Dossier> findByEtudiantId(Long etudiantId);
}
