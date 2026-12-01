package com.postuli.backend.demosite;

import com.postuli.backend.candidature.Candidature;
import com.postuli.backend.candidature.CandidatureRepository;
import com.postuli.backend.candidature.StatutCandidature;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Rattrapage des numéros de dossier (correctif 07, base de développement seulement) : les candidatures envoyées sur
 * le faux site AVANT que Postuli garde le numéro (envoi automatique avant le correctif 06, envoi fait par l'étudiante
 * puis « J'ai envoyé ») n'en ont pas, et la décision publiée sur la page Résultats ne peut pas les retrouver.
 * Pour chacune, on cherche la candidature reçue par le faux site pour le MÊME appel (repéré dans le lien de l'offre)
 * et le MÊME email ; s'il y en a plusieurs, la plus récente reçue avant la date d'envoi (une minute de marge).
 * Un numéro n'est jamais donné à deux candidatures. Rien n'est inventé : sans correspondance, rien ne change.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RattrapageNumerosService {

	/** Candidatures déjà envoyées dont une décision peut encore arriver. */
	static final Set<StatutCandidature> ENVOYEES = EnumSet.of(StatutCandidature.ENVOYEE_CONFIRMEE,
			StatutCandidature.ENVOYEE_DECLAREE, StatutCandidature.EN_ETUDE, StatutCandidature.LISTE_ATTENTE);

	private static final Duration MARGE = Duration.ofMinutes(1);

	private final CandidatureRepository candidatureRepository;
	private final CandidatureDemoRepository candidatureDemoRepository;
	private final AdressesFauxSite fauxSite;

	/** Renvoie le nombre de candidatures qui ont reçu leur numéro. */
	@Transactional
	public int rattraper() {
		Set<String> dejaPris = new HashSet<>(candidatureRepository.numerosConnus());
		int rattrapees = 0;
		for (Candidature candidature : candidatureRepository.findByNumeroDossierIsNullAndStatutIn(ENVOYEES)) {
			String lien = candidature.getOffre().getLienOfficiel();
			Optional<AppelDuLien> appel = fauxSite.estFauxSite(lien) ? appelDuLien(lien) : Optional.empty();
			if (appel.isEmpty()) {
				continue;
			}
			String email = candidature.getEtudiant().getEmail();
			List<CandidatureDemo> recues = candidatureDemoRepository
					.findBySiteAndAppelIdOrderByRecueLeAsc(appel.get().site(), appel.get().appelId()).stream()
					.filter(recue -> !dejaPris.contains(recue.getNumero()) && memeEmail(recue, email))
					.toList();
			Optional<CandidatureDemo> choisie = choisir(recues, candidature.getDateEnvoi());
			if (choisie.isPresent()) {
				String numero = choisie.get().getNumero();
				candidature.setNumeroDossier(numero);
				candidatureRepository.save(candidature);
				dejaPris.add(numero);
				rattrapees++;
				log.info("Rattrapage : numéro {} rattaché à la candidature {}.", numero, candidature.getId());
			}
		}
		return rattrapees;
	}

	/** L'appel désigné par un lien du faux site, ex. /demo/iset-b/candidature?formation=12 → (ISET_B, 12). */
	static Optional<AppelDuLien> appelDuLien(String lien) {
		try {
			URI adresse = URI.create(lien);
			String[] morceaux = adresse.getPath().split("/");
			if (morceaux.length < 4 || adresse.getQuery() == null) {
				return Optional.empty();
			}
			Optional<SiteDemo> site = SiteDemo.depuisSegment(morceaux[2]);
			if (site.isEmpty()) {
				return Optional.empty();
			}
			String cle = site.get().getParametreAppel() + "=";
			for (String parametre : adresse.getQuery().split("&")) {
				if (parametre.startsWith(cle)) {
					return Optional.of(new AppelDuLien(site.get(), Long.valueOf(parametre.substring(cle.length()))));
				}
			}
			return Optional.empty();
		} catch (IllegalArgumentException e) {
			return Optional.empty();
		}
	}

	/** La plus récente reçue avant l'envoi (avec une minute de marge), sinon la plus récente. */
	static Optional<CandidatureDemo> choisir(List<CandidatureDemo> recues, Instant dateEnvoi) {
		Comparator<CandidatureDemo> parDate = Comparator.comparing(CandidatureDemo::getRecueLe);
		if (dateEnvoi != null) {
			Instant limite = dateEnvoi.plus(MARGE);
			Optional<CandidatureDemo> avant = recues.stream().filter(r -> !r.getRecueLe().isAfter(limite)).max(parDate);
			if (avant.isPresent()) {
				return avant;
			}
		}
		return recues.stream().max(parDate);
	}

	/** Le formulaire A appelle le champ « email », le formulaire B « courriel ». */
	private static boolean memeEmail(CandidatureDemo recue, String email) {
		Object valeur = recue.getDonnees().getOrDefault("email", recue.getDonnees().get("courriel"));
		return valeur != null && email != null && valeur.toString().trim().equalsIgnoreCase(email.trim());
	}

	record AppelDuLien(SiteDemo site, Long appelId) {
	}
}
