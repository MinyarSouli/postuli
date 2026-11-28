package com.postuli.backend.candidature;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux candidatures ; l'offre et son établissement sont chargés dans la même requête (pas de N+1). */
public interface CandidatureRepository extends JpaRepository<Candidature, Long> {

	boolean existsByEtudiantIdAndOffreId(Long etudiantId, Long offreId);

	@EntityGraph(attributePaths = {"offre", "offre.etablissement"})
	List<Candidature> findByEtudiantId(Long etudiantId);

	/** La candidature, seulement si elle appartient à cette étudiante (sinon vide). */
	@EntityGraph(attributePaths = {"offre", "offre.etablissement"})
	Optional<Candidature> findByIdAndEtudiantId(Long id, Long etudiantId);
}
