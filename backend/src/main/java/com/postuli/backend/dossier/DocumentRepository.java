package com.postuli.backend.dossier;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux métadonnées des documents téléversés. */
public interface DocumentRepository extends JpaRepository<Document, Long> {

	/** Le document, seulement s'il appartient au dossier de cette étudiante (sinon vide). */
	Optional<Document> findByIdAndDossierEtudiantId(Long id, Long etudiantId);
}
