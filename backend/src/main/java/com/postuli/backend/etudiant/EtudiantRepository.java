package com.postuli.backend.etudiant;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux comptes ; la recherche par email sert à la connexion et à refuser les doublons. */
public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {

	Optional<Etudiant> findByEmail(String email);

	boolean existsByEmail(String email);
}
