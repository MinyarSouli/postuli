package com.postuli.backend.notification;

import com.postuli.backend.candidature.Candidature;
import com.postuli.backend.candidature.CandidatureRepository;
import com.postuli.backend.candidature.StatutCandidature;
import com.postuli.backend.dossier.DossierRepository;
import com.postuli.backend.offre.Offre;
import com.postuli.backend.offre.OffreRepository;
import com.postuli.backend.offre.StatutOffre;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Notifications push (BF22, BF23) :
 * - nouvelle offre OUVERTE → les étudiantes dont les PRÉFÉRENCES correspondent (pas d'éligibilité côté serveur) ;
 * - rappels J−3 et J−1 des candidatures encore À envoyer ;
 * - candidature passée à ENVOYEE_CONFIRMEE (envoi confirmé par le faux site, phase 17).
 * L'envoi passe par EnvoiPush : FCM s'il est configuré, sinon le journal.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

	private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private final OffreRepository offreRepository;
	private final DossierRepository dossierRepository;
	private final CandidatureRepository candidatureRepository;
	private final DeviceTokenRepository deviceTokenRepository;
	private final EnvoiPush envoiPush;

	/**
	 * Écoute l'ouverture d'une offre APRÈS la validation de la transaction qui l'a ouverte, dans une nouvelle
	 * transaction (l'ancienne est terminée).
	 */
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	@Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
	public void surOffreOuverte(OffreOuverteEvent event) {
		notifierNouvelleOffre(event.offreId());
	}

	/** Nouvelle offre OUVERTE → étudiantes dont les préférences correspondent ; renvoie le nombre de téléphones visés. */
	@Transactional(readOnly = true)
	public int notifierNouvelleOffre(Long offreId) {
		Offre offre = offreRepository.findById(offreId).orElse(null);
		if (offre == null || offre.getStatut() != StatutOffre.OUVERTE) {
			return 0;
		}
		List<Long> interessees = dossierRepository.findAll().stream()
				.filter(dossier -> CorrespondancePreferences.correspond(dossier, offre))
				.map(dossier -> dossier.getEtudiant().getId())
				.toList();
		List<String> jetons = jetonsDe(interessees);
		if (jetons.isEmpty()) {
			return 0;
		}
		envoiPush.envoyer(jetons, new MessagePush(
				"Nouvelle offre : " + offre.getTitre(),
				offre.getEtablissement().getNom() + " · ouvre l'app pour voir si tu es éligible.",
				Map.of("type", MessagePush.NOUVELLE_OFFRE, "offreId", offre.getId().toString())));
		return jetons.size();
	}

	/**
	 * Rappels des candidatures À envoyer dont la date limite est dans 3 jours ou demain (BF23) ;
	 * renvoie le nombre de rappels préparés. Lancé chaque jour par RappelScheduler (si activé).
	 */
	@Transactional(readOnly = true)
	public int envoyerRappels(LocalDate aujourdhui) {
		List<Candidature> aRappeler = candidatureRepository.findByStatutAndOffreDateLimiteIn(
				StatutCandidature.A_ENVOYER, List.of(aujourdhui.plusDays(1), aujourdhui.plusDays(3)));
		Map<Long, List<Candidature>> parEtudiante = aRappeler.stream()
				.collect(Collectors.groupingBy(candidature -> candidature.getEtudiant().getId()));
		parEtudiante.forEach((etudiantId, candidatures) -> {
			List<String> jetons = jetonsDe(List.of(etudiantId));
			if (jetons.isEmpty()) {
				return;
			}
			for (Candidature candidature : candidatures) {
				long jours = ChronoUnit.DAYS.between(aujourdhui, candidature.getOffre().getDateLimite());
				envoiPush.envoyer(jetons, new MessagePush(
						jours == 1 ? "Date limite demain" : "Date limite dans " + jours + " jours",
						candidature.getOffre().getTitre() + " : candidature encore à envoyer (avant le "
								+ FORMAT_DATE.format(candidature.getOffre().getDateLimite()) + ").",
						Map.of("type", MessagePush.RAPPEL_DATE_LIMITE, "offreId", candidature.getOffre().getId().toString())));
			}
		});
		return aRappeler.size();
	}

	/** Écoute la confirmation d'un envoi (phase 17), après la validation de la transaction. */
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	@Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
	public void surEnvoiConfirme(EnvoiConfirmeEvent event) {
		notifierEnvoiConfirme(event.candidatureId());
	}

	/** Envoi confirmé par le faux site → l'étudiante (BF23) ; renvoie le nombre de téléphones visés. */
	@Transactional(readOnly = true)
	public int notifierEnvoiConfirme(Long candidatureId) {
		Candidature candidature = candidatureRepository.findWithOffreById(candidatureId).orElse(null);
		if (candidature == null || candidature.getStatut() != StatutCandidature.ENVOYEE_CONFIRMEE) {
			return 0;
		}
		List<String> jetons = jetonsDe(List.of(candidature.getEtudiant().getId()));
		if (!jetons.isEmpty()) {
			envoiPush.envoyer(jetons, new MessagePush(
					"Candidature envoyée",
					candidature.getOffre().getTitre() + " : l'établissement a confirmé la réception.",
					Map.of("type", MessagePush.ENVOI_CONFIRME, "offreId", candidature.getOffre().getId().toString())));
		}
		return jetons.size();
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	@Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
	public void surDecision(DecisionCandidatureEvent event) {
		notifierDecision(event.candidatureId());
	}

	/** Décision de l'établissement lue par le surveillant → l'étudiante (correctif 06) ; nombre de téléphones visés. */
	@Transactional(readOnly = true)
	public int notifierDecision(Long candidatureId) {
		Candidature candidature = candidatureRepository.findWithOffreById(candidatureId).orElse(null);
		if (candidature == null) {
			return 0;
		}
		String titre = switch (candidature.getStatut()) {
			case ACCEPTEE -> "Candidature acceptée";
			case REFUSEE -> "Candidature refusée";
			case LISTE_ATTENTE -> "Liste d'attente";
			default -> null;
		};
		if (titre == null) {
			return 0;
		}
		List<String> jetons = jetonsDe(List.of(candidature.getEtudiant().getId()));
		if (!jetons.isEmpty()) {
			envoiPush.envoyer(jetons, new MessagePush(titre,
					candidature.getOffre().getTitre() + " · " + candidature.getOffre().getEtablissement().getNom(),
					Map.of("type", MessagePush.DECISION, "offreId", candidature.getOffre().getId().toString())));
		}
		return jetons.size();
	}

	private List<String> jetonsDe(List<Long> etudiantIds) {
		if (etudiantIds.isEmpty()) {
			return List.of();
		}
		return deviceTokenRepository.findByEtudiantIdIn(etudiantIds).stream().map(DeviceToken::getToken).toList();
	}
}
