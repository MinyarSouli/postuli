package com.postuli.backend.candidature;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.postuli.backend.autofill.AutoSubmitService;
import com.postuli.backend.candidature.dto.BatchRequestDto;
import com.postuli.backend.candidature.dto.BatchResultDto;
import com.postuli.backend.candidature.dto.CandidatureDto;
import com.postuli.backend.candidature.dto.CandidatureRequestDto;
import com.postuli.backend.candidature.dto.EchecDto;
import com.postuli.backend.candidature.mapper.CandidatureMapper;
import com.postuli.backend.common.ConflitException;
import com.postuli.backend.common.Libelles;
import com.postuli.backend.common.RegleMetierException;
import com.postuli.backend.common.RessourceIntrouvableException;
import com.postuli.backend.dossier.DossierService;
import com.postuli.backend.etudiant.EtudiantRepository;
import com.postuli.backend.offre.Offre;
import com.postuli.backend.offre.OffreRepository;
import com.postuli.backend.offre.StatutOffre;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Règles des candidatures (BF16 à BF18) :
 * - on postule seulement à une offre visible, OUVERTE, déjà ouverte et dont la date limite n'est pas dépassée ;
 * - une seule candidature par offre et par étudiante ;
 * - le dossier doit être enregistré : sa copie (snapshot) est gardée avec la candidature (BF8) ;
 * - le score vient du juge de l'app et n'est jamais recalculé (section 10) ;
 * - offre du faux site et verdict du juge ELIGIBLE : le serveur envoie lui-même le formulaire du faux site et la
 *   candidature passe à ENVOYEE_CONFIRMEE (correctif 03) ; sinon, ou si l'envoi échoue, elle reste A_ENVOYER ;
 * - après l'envoi, l'étudiante fait avancer le statut elle-même, selon les transitions de la section 10.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CandidatureService {

	/** Date limite la plus proche d'abord (les plus urgentes en haut), sans date limite à la fin, puis par id. */
	private static final Comparator<Candidature> PAR_DATE_LIMITE = Comparator
			.comparing((Candidature c) -> c.getOffre().getDateLimite(), Comparator.nullsLast(Comparator.naturalOrder()))
			.thenComparing(Candidature::getId);

	/**
	 * Statuts que l'étudiante peut choisir, selon le statut actuel (section 10). ENVOYEE_CONFIRMEE n'y figure
	 * jamais comme destination : seul le serveur le pose, quand le faux site confirme. ACCEPTEE et REFUSEE sont finaux.
	 */
	private static final Map<StatutCandidature, Set<StatutCandidature>> TRANSITIONS = new EnumMap<>(StatutCandidature.class);

	static {
		Set<StatutCandidature> suivi = EnumSet.of(StatutCandidature.EN_ETUDE, StatutCandidature.ACCEPTEE,
				StatutCandidature.REFUSEE, StatutCandidature.LISTE_ATTENTE);
		TRANSITIONS.put(StatutCandidature.A_ENVOYER, EnumSet.of(StatutCandidature.ENVOYEE_DECLAREE));
		TRANSITIONS.put(StatutCandidature.ENVOYEE_CONFIRMEE, suivi);
		TRANSITIONS.put(StatutCandidature.ENVOYEE_DECLAREE, suivi);
		TRANSITIONS.put(StatutCandidature.EN_ETUDE, suivi);
		TRANSITIONS.put(StatutCandidature.LISTE_ATTENTE, suivi);
	}

	private final CandidatureRepository candidatureRepository;
	private final OffreRepository offreRepository;
	private final EtudiantRepository etudiantRepository;
	private final DossierService dossierService;
	private final CandidatureMapper candidatureMapper;
	private final JsonMapper jsonMapper;
	private final AutoSubmitService autoSubmitService;

	public List<CandidatureDto> listerCandidatures(Long etudiantId) {
		return candidatureRepository.findByEtudiantId(etudiantId).stream()
				.sorted(PAR_DATE_LIMITE)
				.map(candidatureMapper::toDto)
				.toList();
	}

	/**
	 * Postuler à une offre (BF16) : statut A_ENVOYER, avec le score de l'app et la copie du dossier ;
	 * ENVOYEE_CONFIRMEE si l'envoi automatique au faux site a réussi.
	 */
	@Transactional
	public CandidatureDto postuler(Long etudiantId, CandidatureRequestDto requete) {
		Map<String, Object> snapshot = snapshotDuDossier(etudiantId);
		return candidatureMapper.toDto(creerEtEnvoyer(etudiantId, requete, snapshot));
	}

	/**
	 * Candidature groupée (BF17). Chaque offre est traitée à part : les règles sont vérifiées AVANT toute écriture,
	 * donc un refus (404, 409, 422) n'annule pas les autres ; il est simplement ajouté à la liste des échecs.
	 */
	@Transactional
	public BatchResultDto postulerPlusieurs(Long etudiantId, BatchRequestDto requete) {
		Map<String, Object> snapshot = snapshotDuDossier(etudiantId);
		List<CandidatureDto> creees = new ArrayList<>();
		List<EchecDto> echecs = new ArrayList<>();
		for (CandidatureRequestDto element : requete.candidatures()) {
			try {
				creees.add(candidatureMapper.toDto(creerEtEnvoyer(etudiantId, element, snapshot)));
			} catch (RessourceIntrouvableException e) {
				echecs.add(new EchecDto(element.offreId(), "INTROUVABLE", e.getMessage()));
			} catch (ConflitException e) {
				echecs.add(new EchecDto(element.offreId(), "CONFLIT", e.getMessage()));
			} catch (RegleMetierException e) {
				echecs.add(new EchecDto(element.offreId(), "REGLE_METIER", e.getMessage()));
			}
		}
		return new BatchResultDto(creees, echecs);
	}

	/** Mise à jour du statut par l'étudiante (BF18) ; ENVOYEE_DECLAREE remplit la date d'envoi. */
	@Transactional
	public CandidatureDto changerStatut(Long etudiantId, Long candidatureId, StatutCandidature nouveau) {
		return changerStatut(etudiantId, candidatureId, nouveau, null);
	}

	/**
	 * Idem, avec le numéro de dossier donné par le site quand l'étudiante a envoyé elle-même (correctif 07) :
	 * gardé avec ENVOYEE_DECLAREE pour que le surveillant retrouve la décision sur la page Résultats.
	 */
	@Transactional
	public CandidatureDto changerStatut(Long etudiantId, Long candidatureId, StatutCandidature nouveau, String numeroDossier) {
		Candidature candidature = candidatureRepository.findByIdAndEtudiantId(candidatureId, etudiantId)
				.orElseThrow(() -> new RessourceIntrouvableException(
						"Aucune candidature avec l'identifiant " + candidatureId + "."));
		StatutCandidature actuel = candidature.getStatut();
		if (!TRANSITIONS.getOrDefault(actuel, Set.of()).contains(nouveau)) {
			throw new RegleMetierException("Passage de " + actuel + " à " + nouveau + " interdit.");
		}
		candidature.setStatut(nouveau);
		if (nouveau == StatutCandidature.ENVOYEE_DECLAREE) {
			candidature.setDateEnvoi(Instant.now());
			String numero = Libelles.propre(numeroDossier);
			if (numero != null) {
				candidature.setNumeroDossier(numero);
			}
		}
		return candidatureMapper.toDto(candidatureRepository.saveAndFlush(candidature));
	}

	/** Crée la candidature, puis l'envoie au faux site si le juge de l'app l'a déclarée éligible. */
	private Candidature creerEtEnvoyer(Long etudiantId, CandidatureRequestDto requete, Map<String, Object> snapshot) {
		Candidature candidature = creer(etudiantId, requete, snapshot);
		if (requete.eligibilite() == VerdictJuge.ELIGIBLE) {
			autoSubmitService.envoyerSiFauxSite(candidature);
		}
		return candidature;
	}

	/** Vérifie les règles puis enregistre. Méthode privée : ses exceptions ne marquent pas la transaction en échec. */
	private Candidature creer(Long etudiantId, CandidatureRequestDto requete, Map<String, Object> snapshot) {
		Offre offre = offreRepository.findById(requete.offreId())
				.filter(o -> o.getStatut() != StatutOffre.A_VALIDER)
				.orElseThrow(() -> new RessourceIntrouvableException(
						"Aucune offre avec l'identifiant " + requete.offreId() + "."));
		verifierOffreOuverte(offre);
		if (candidatureRepository.existsByEtudiantIdAndOffreId(etudiantId, offre.getId())) {
			throw new ConflitException("Candidature déjà existante pour cette offre.");
		}

		Candidature candidature = new Candidature();
		candidature.setEtudiant(etudiantRepository.getReferenceById(etudiantId));
		candidature.setOffre(offre);
		candidature.setStatut(StatutCandidature.A_ENVOYER);
		candidature.setScoreCalcule(requete.scoreCalcule());
		candidature.getDossierSnapshot().putAll(snapshot);
		// saveAndFlush : l'INSERT part tout de suite (updatedAt rempli, doublon suivant détecté dans le même lot)
		return candidatureRepository.saveAndFlush(candidature);
	}

	private static void verifierOffreOuverte(Offre offre) {
		LocalDate aujourdhui = LocalDate.now();
		if (offre.getStatut() != StatutOffre.OUVERTE) {
			throw new RegleMetierException("Cette offre est fermée.");
		}
		if (offre.getDateOuverture() != null && aujourdhui.isBefore(offre.getDateOuverture())) {
			throw new RegleMetierException("Les candidatures ouvrent le " + offre.getDateOuverture() + ".");
		}
		if (offre.getDateLimite() != null && aujourdhui.isAfter(offre.getDateLimite())) {
			throw new RegleMetierException("La date limite (" + offre.getDateLimite() + ") est dépassée.");
		}
	}

	/** Copie du dossier actuel (même contenu que GET /dossier) en JSON ; refus si aucun dossier n'est enregistré. */
	private Map<String, Object> snapshotDuDossier(Long etudiantId) {
		return dossierService.trouverDossier(etudiantId)
				.map(dossier -> jsonMapper.convertValue(dossier, new TypeReference<Map<String, Object>>() { }))
				.orElseThrow(() -> new RegleMetierException("Enregistre ton dossier avant de postuler."));
	}
}
