package com.postuli.backend.dossier;

import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux métadonnées des documents téléversés. */
public interface DocumentRepository extends JpaRepository<Document, Long> {
}
