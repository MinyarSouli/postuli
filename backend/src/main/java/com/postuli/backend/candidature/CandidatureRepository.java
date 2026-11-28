package com.postuli.backend.candidature;

import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux candidatures. */
public interface CandidatureRepository extends JpaRepository<Candidature, Long> {
}
