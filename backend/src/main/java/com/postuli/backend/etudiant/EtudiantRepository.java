package com.postuli.backend.etudiant;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux comptes ; la recherche par email servira à la connexion (phase 4). */
public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {

	Optional<Etudiant> findByEmail(String email);
}
