package com.postuli.backend.candidature;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Accès aux candidatures ; l'offre et son établissement sont chargés dans la même requête (pas de N+1). */
public interface CandidatureRepository extends JpaRepository<Candidature, Long> {

	boolean existsByEtudiantIdAndOffreId(Long etudiantId, Long offreId);

	@EntityGraph(attributePaths = {"offre", "offre.etablissement"})
	List<Candidature> findByEtudiantId(Long etudiantId);

	/** La candidature, seulement si elle appartient à cette étudiante (sinon vide). */
	@EntityGraph(attributePaths = {"offre", "offre.etablissement"})
	Optional<Candidature> findByIdAndEtudiantId(Long id, Long etudiantId);

	/** Candidatures d'un statut dont la date limite tombe l'un de ces jours (rappels J-3 et J-1, phase 16). */
	@EntityGraph(attributePaths = {"offre", "offre.etablissement"})
	List<Candidature> findByStatutAndOffreDateLimiteIn(StatutCandidature statut, Collection<LocalDate> dates);

	/** La candidature avec son offre (notification d'envoi confirmé). */
	@EntityGraph(attributePaths = {"offre", "offre.etablissement"})
	Optional<Candidature> findWithOffreById(Long id);

	/** Candidatures envoyées sans numéro de dossier connu (rattrapage, correctif 07). */
	@EntityGraph(attributePaths = {"offre", "etudiant"})
	List<Candidature> findByNumeroDossierIsNullAndStatutIn(Collection<StatutCandidature> statuts);

	/** Numéros de dossier déjà rattachés à une candidature. */
	@Query("select c.numeroDossier from Candidature c where c.numeroDossier is not null")
	List<String> numerosConnus();

	/** Candidature envoyée automatiquement, retrouvée par le numéro de dossier du faux site (correctif 06). */
	@EntityGraph(attributePaths = {"offre", "offre.etablissement"})
	Optional<Candidature> findByNumeroDossier(String numeroDossier);
}
