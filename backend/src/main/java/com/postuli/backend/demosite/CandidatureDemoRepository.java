package com.postuli.backend.demosite;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux candidatures reçues par le faux site. */
public interface CandidatureDemoRepository extends JpaRepository<CandidatureDemo, Long> {

	@EntityGraph(attributePaths = "appel")
	Optional<CandidatureDemo> findBySiteAndNumero(SiteDemo site, String numero);

	/** Les dernières candidatures reçues (page d'administration), appel chargé dans la même requête. */
	@EntityGraph(attributePaths = "appel")
	List<CandidatureDemo> findTop20ByOrderByRecueLeDesc();

	boolean existsByNumero(String numero);

	/** Candidatures reçues pour un appel, dans l'ordre d'arrivée (rattrapage des numéros, correctif 07). */
	List<CandidatureDemo> findBySiteAndAppelIdOrderByRecueLeAsc(SiteDemo site, Long appelId);

	/** Candidature reçue par son numéro de dossier (décision prise sur /demo/admin). */
	Optional<CandidatureDemo> findByNumero(String numero);

	/** Page Résultats d'un site (correctif 06) : les candidatures décidées, la plus récente d'abord. */
	@EntityGraph(attributePaths = "appel")
	List<CandidatureDemo> findBySiteAndDecisionIsNotNullOrderByDecideLeDesc(SiteDemo site);
}
