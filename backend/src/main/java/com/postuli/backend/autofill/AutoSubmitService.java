package com.postuli.backend.autofill;

import com.postuli.backend.autofill.dto.MappingDto;
import com.postuli.backend.candidature.Candidature;
import com.postuli.backend.candidature.CandidatureRepository;
import com.postuli.backend.candidature.StatutCandidature;
import com.postuli.backend.candidature.dto.CandidatureDto;
import com.postuli.backend.candidature.mapper.CandidatureMapper;
import com.postuli.backend.common.RegleMetierException;
import com.postuli.backend.common.RessourceIntrouvableException;
import com.postuli.backend.dossier.Dossier;
import com.postuli.backend.dossier.DossierRepository;
import com.postuli.backend.notification.EnvoiConfirmeEvent;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Envoi automatique d'une candidature (BF25), UNIQUEMENT sur le faux site : le serveur remplit le formulaire de
 * l'établissement avec le dossier enregistré, l'envoie, lit le numéro de dossier, puis pose ENVOYEE_CONFIRMEE
 * (statut que seul le serveur peut poser, section 10) et prévient l'étudiante (EnvoiConfirmeEvent, BF23).
 * Deux entrées :
 * - envoyer() : POST /candidatures/{id}/envoi-automatique (nouvel essai depuis l'app), erreurs en 404 / 422 / 502 ;
 * - envoyerSiFauxSite() : appelé par CandidatureService juste après « Postuler » (correctif 03) ; il ne lance
 *   jamais d'exception, pour ne pas annuler la création de la candidature si l'envoi échoue.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AutoSubmitService {

	private final CandidatureRepository candidatureRepository;
	private final DossierRepository dossierRepository;
	private final AutofillService autofillService;
	private final RemplisseurFormulaire remplisseur;
	private final CandidatureMapper candidatureMapper;
	private final ApplicationEventPublisher evenements;

	@Transactional
	public CandidatureDto envoyer(Long etudiantId, Long candidatureId) {
		Candidature candidature = candidatureRepository.findByIdAndEtudiantId(candidatureId, etudiantId)
				.orElseThrow(() -> new RessourceIntrouvableException("Aucune candidature avec l'identifiant " + candidatureId + "."));
		if (candidature.getStatut() != StatutCandidature.A_ENVOYER) {
			throw new RegleMetierException("Cette candidature n'est plus à envoyer (statut " + candidature.getStatut() + ").");
		}
		MappingDto formulaire;
		try {
			formulaire = autofillService.mappingOffre(candidature.getOffre().getId());
		} catch (RessourceIntrouvableException e) {
			throw new RegleMetierException("Aucun formulaire connu pour cette offre : envoie ta candidature toi-même.");
		}
		if (!formulaire.envoiAutomatique()) {
			throw new RegleMetierException("L'envoi automatique est réservé au site de démonstration : sur un vrai site, "
					+ "utilise le pré-remplissage et envoie toi-même.");
		}
		Dossier dossier = dossierRepository.findByEtudiantId(etudiantId)
				.orElseThrow(() -> new RegleMetierException("Enregistre ton dossier avant l'envoi automatique."));
		return candidatureMapper.toDto(remplirEtConfirmer(candidature, formulaire, dossier));
	}

	/**
	 * Envoie [candidature] (déjà enregistrée, A_ENVOYER) si son offre vient du faux site ; renvoie vrai si l'envoi
	 * est confirmé. Vrai site, formulaire inconnu, dossier absent ou envoi refusé : faux, et la candidature reste
	 * A_ENVOYER. Sans @Transactional : elle rejoint la transaction de l'appelant sans pouvoir la marquer en échec.
	 */
	public boolean envoyerSiFauxSite(Candidature candidature) {
		try {
			Optional<MappingDto> formulaire = autofillService.formulaireDe(candidature.getOffre());
			if (formulaire.isEmpty() || !formulaire.get().envoiAutomatique()) {
				return false;
			}
			Optional<Dossier> dossier = dossierRepository.findByEtudiantId(candidature.getEtudiant().getId());
			if (dossier.isEmpty()) {
				return false;
			}
			remplirEtConfirmer(candidature, formulaire.get(), dossier.get());
			return true;
		} catch (RuntimeException e) {
			log.warn("Envoi automatique de la candidature {} impossible, elle reste à envoyer : {}",
					candidature.getId(), e.getMessage());
			return false;
		}
	}

	private Candidature remplirEtConfirmer(Candidature candidature, MappingDto formulaire, Dossier dossier) {
		Map<String, String> valeurs = ValeursDossier.valeurs(
				autofillService.correspondances(formulaire.siteId()), dossier, candidature.getEtudiant());

		String numero = remplisseur.remplirEtEnvoyer(formulaire.url(), valeurs);

		candidature.setStatut(StatutCandidature.ENVOYEE_CONFIRMEE);
		candidature.setDateEnvoi(Instant.now());
		// Gardé pour retrouver la décision sur la page Résultats du faux site (correctif 06)
		candidature.setNumeroDossier(numero);
		Candidature enregistree = candidatureRepository.saveAndFlush(candidature);
		evenements.publishEvent(new EnvoiConfirmeEvent(enregistree.getId()));
		log.info("Candidature {} envoyée automatiquement (dossier {} sur le faux site).", enregistree.getId(), numero);
		return enregistree;
	}
}
