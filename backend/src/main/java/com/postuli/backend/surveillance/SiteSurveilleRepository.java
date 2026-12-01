package com.postuli.backend.surveillance;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux sites surveillés. */
public interface SiteSurveilleRepository extends JpaRepository<SiteSurveille, Long> {

	/** Les sites à visiter par la tâche planifiée. */
	List<SiteSurveille> findByActifTrueOrderByIdAsc();

	List<SiteSurveille> findAllByOrderByIdAsc();

	/** Les sites de cet établissement dont on connaît le formulaire de candidature (phase 17). */
	List<SiteSurveille> findByEtablissementIdAndUrlFormulaireIsNotNullOrderByIdAsc(Long etablissementId);

	/** Sites actifs qui publient une page Résultats (correctif 06). */
	List<SiteSurveille> findByActifTrueAndUrlResultatsIsNotNullOrderByIdAsc();
}
