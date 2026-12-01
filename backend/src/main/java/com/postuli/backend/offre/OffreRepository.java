package com.postuli.backend.offre;

import java.util.List;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

/**
 * Accès aux offres ; les conditions et pièces demandées sont enregistrées avec elles (cascade).
 * JpaSpecificationExecutor permet la recherche filtrée (voir {@link OffreSpecifications}).
 */
public interface OffreRepository extends JpaRepository<Offre, Long>, JpaSpecificationExecutor<Offre> {

	/** Recherche filtrée ; l'établissement est chargé dans la même requête SQL (évite le problème « N+1 »). */
	@Override
	@EntityGraph(attributePaths = "etablissement")
	List<Offre> findAll(Specification<Offre> spec);

	/** Offres d'un statut (ex. A_VALIDER pour l'administrateur), établissement chargé. */
	@EntityGraph(attributePaths = "etablissement")
	List<Offre> findByStatutOrderByIdAsc(StatutOffre statut);

	/** Toutes les offres, tous statuts confondus (administration), établissement chargé. */
	@EntityGraph(attributePaths = "etablissement")
	List<Offre> findAllByOrderByIdAsc();

	/** Évite que le surveillant recrée une offre déjà connue (même établissement, même titre). */
	boolean existsByEtablissementIdAndTitreIgnoreCase(Long etablissementId, String titre);

	/** Domaines déjà utilisés par les offres (correctif 06 : un domaine saisi autrement est ramené à celui-ci). */
	@Query("select distinct o.domaine from Offre o")
	List<String> domainesConnus();

	/** Villes déjà portées par des offres (correctif 06). */
	@Query("select distinct o.ville from Offre o where o.ville is not null")
	List<String> villesConnues();
}
