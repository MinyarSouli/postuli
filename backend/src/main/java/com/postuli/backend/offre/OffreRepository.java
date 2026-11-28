package com.postuli.backend.offre;

import java.util.List;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Accès aux offres ; les conditions et pièces demandées sont enregistrées avec elles (cascade).
 * JpaSpecificationExecutor permet la recherche filtrée (voir {@link OffreSpecifications}).
 */
public interface OffreRepository extends JpaRepository<Offre, Long>, JpaSpecificationExecutor<Offre> {

	/** Recherche filtrée ; l'établissement est chargé dans la même requête SQL (évite le problème « N+1 »). */
	@Override
	@EntityGraph(attributePaths = "etablissement")
	List<Offre> findAll(Specification<Offre> spec);
}
