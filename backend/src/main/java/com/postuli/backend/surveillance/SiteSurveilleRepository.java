package com.postuli.backend.surveillance;

import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux sites surveillés. */
public interface SiteSurveilleRepository extends JpaRepository<SiteSurveille, Long> {
}
