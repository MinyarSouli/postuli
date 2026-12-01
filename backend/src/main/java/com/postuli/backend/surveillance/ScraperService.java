package com.postuli.backend.surveillance;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.postuli.backend.common.Libelles;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Lecture et analyse des pages surveillées avec Jsoup (BF21) :
 * - lire() télécharge la page ;
 * - empreinte() résume son TEXTE en SHA-256 (un changement de mise en page seule ne compte pas) ;
 * - detecter() repère les appels qui contiennent un mot-clé (majuscules et accents ignorés).
 * Deux façons de lire une page : la structure du faux site (article.appel, phase 14, avec les conditions, pièces,
 * formule et seuil en attributs data-* depuis le correctif 03), sinon une lecture générique des titres, éléments
 * de liste et liens (titre, lien et date limite seulement).
 */
@Service
public class ScraperService {

	private static final Pattern DATE_FR = Pattern.compile("\\b(\\d{1,2})/(\\d{1,2})/(\\d{4})\\b");
	private static final DateTimeFormatter FORMAT_DATE_FR = DateTimeFormatter.ofPattern("d/M/uuuu");
	/** Un appel plus court ou plus long que ça est plutôt un menu ou un paragraphe entier. */
	private static final int TITRE_MIN = 8;
	private static final int TITRE_MAX = 255;

	private final String userAgent;
	private final Duration delai;

	public ScraperService(@Value("${postuli.surveillance.user-agent:PostuliSurveillant/1.0}") String userAgent,
			@Value("${postuli.surveillance.delai-lecture:PT10S}") Duration delai) {
		this.userAgent = userAgent;
		this.delai = delai;
	}

	/** Télécharge et analyse la page (IOException si le site ne répond pas ou renvoie une erreur). */
	public Document lire(String url) throws IOException {
		return Jsoup.connect(url).userAgent(userAgent).timeout((int) delai.toMillis()).get();
	}

	/** Empreinte du texte visible de la page : deux pages au même texte ont la même empreinte. */
	public String empreinte(Document page) {
		String texte = page.body() == null ? "" : page.body().text().replaceAll("\\s+", " ").trim();
		try {
			byte[] hash = MessageDigest.getInstance("SHA-256").digest(texte.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(hash);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("SHA-256 indisponible", e);
		}
	}

	/**
	 * Les appels de la page.
	 * - Page structurée (article.appel, faux site) : chaque article EST un appel, sans filtre de mots-clés
	 *   (correctif 07 : « Cycle d'ingénieur » était ignoré faute de contenir « cycle ingénieur ») ; un appel par lien.
	 * - Page quelconque (vrais sites) : seulement les éléments qui contiennent un mot-clé, sans doublon de titre.
	 */
	public List<AppelDetecte> detecter(Document page, Collection<String> motsCles) {
		if (estStructuree(page)) {
			Set<String> liensVus = new LinkedHashSet<>();
			return lectureStructuree(page).stream()
					.filter(appel -> liensVus.add(appel.lien() != null ? appel.lien() : normaliser(appel.titre())))
					.toList();
		}
		List<String> mots = motsCles.stream().map(ScraperService::normaliser).filter(mot -> !mot.isEmpty()).toList();
		List<AppelDetecte> candidats = lectureGenerique(page);

		Set<String> titresVus = new LinkedHashSet<>();
		List<AppelDetecte> appels = new ArrayList<>();
		for (AppelDetecte candidat : candidats) {
			String texte = normaliser(candidat.texte());
			boolean pertinent = mots.stream().anyMatch(texte::contains);
			if (pertinent && titresVus.add(normaliser(candidat.titre()))) {
				appels.add(candidat);
			}
		}
		return appels;
	}

	/** Vrai si la page suit la structure du faux site (un article.appel par appel). */
	public boolean estStructuree(Document page) {
		return !page.select("article.appel").isEmpty();
	}

	/**
	 * Pages qui suivent la structure du faux site : un article.appel par appel, avec des classes stables.
	 * Les conditions, pièces, formule et seuil sont lus dans les attributs data-* (valeurs exactes).
	 */
	private List<AppelDetecte> lectureStructuree(Document page) {
		List<AppelDetecte> appels = new ArrayList<>();
		for (Element article : page.select("article.appel")) {
			Element titre = article.selectFirst(".appel-titre, h1, h2, h3");
			if (titre == null) {
				continue;
			}
			Element limite = article.selectFirst("time.appel-date-limite[datetime]");
			if (limite == null) {
				limite = article.selectFirst("time[datetime]");
			}
			Element ouverture = article.selectFirst("time.appel-date-ouverture[datetime]");
			Element domaine = article.selectFirst(".appel-domaine");
			Element type = article.selectFirst(".appel-type");
			Element seuil = article.selectFirst(".appel-seuil[data-valeur]");
			Element ville = article.selectFirst(".appel-ville");
			appels.add(new AppelDetecte(
					couper(titre.text()),
					lienPostuler(article),
					limite == null ? null : dateIso(limite.attr("datetime")),
					domaine == null ? null : domaine.text().trim(),
					article.text(),
					type == null ? null : type.text().trim(),
					ouverture == null ? null : dateIso(ouverture.attr("datetime")),
					conditions(article),
					article.select(".appel-pieces [data-piece]").eachAttr("data-piece"),
					formule(article),
					seuil == null ? null : nombre(seuil.attr("data-valeur")),
					ville == null ? null : ville.text().trim()));
		}
		return appels;
	}

	/**
	 * Lignes d'une page Résultats (correctif 06) : un tr.resultat par décision, avec data-numero, data-decision et
	 * time[datetime] (instant ISO). Les lignes sans numéro ou sans décision sont ignorées.
	 */
	public List<ResultatLu> lireResultats(Document page) {
		List<ResultatLu> resultats = new ArrayList<>();
		for (Element ligne : page.select("tr.resultat[data-numero][data-decision]")) {
			String numero = ligne.attr("data-numero").trim();
			String decision = ligne.attr("data-decision").trim();
			if (numero.isEmpty() || decision.isEmpty()) {
				continue;
			}
			Element date = ligne.selectFirst("time[datetime]");
			resultats.add(new ResultatLu(numero, decision, date == null ? null : instant(date.attr("datetime"))));
		}
		return resultats;
	}

	private static Instant instant(String texte) {
		try {
			return Instant.parse(texte.trim());
		} catch (DateTimeParseException e) {
			return null;
		}
	}

	private static List<AppelDetecte.ConditionLue> conditions(Element article) {
		List<AppelDetecte.ConditionLue> conditions = new ArrayList<>();
		for (Element condition : article.select(".appel-conditions [data-type]")) {
			String valeur = condition.attr("data-valeur").trim();
			if (valeur.isEmpty()) {
				continue;
			}
			String cible = condition.attr("data-cible").trim();
			conditions.add(new AppelDetecte.ConditionLue(condition.attr("data-type").trim(), valeur,
					cible.isEmpty() ? null : cible));
		}
		return conditions;
	}

	/** Formule au format de formule_score ; vide si un coefficient manque ou n'est pas un nombre. */
	private static Map<String, Object> formule(Element article) {
		Element formule = article.selectFirst(".appel-formule");
		if (formule == null) {
			return Map.of();
		}
		Map<String, Object> resultat = new LinkedHashMap<>();
		for (String[] cle : new String[][] {{"data-l1", "moy_l1"}, {"data-l2", "moy_l2"}, {"data-l3", "moy_l3"},
				{"data-diviseur", "diviseur"}}) {
			Double valeur = nombre(formule.attr(cle[0]));
			if (valeur == null) {
				return Map.of();
			}
			resultat.put(cle[1], valeur);
		}
		return resultat;
	}

	/** Le lien « Postuler » (a.bouton) de l'appel s'il existe, sinon son premier lien. */
	private static String lienPostuler(Element article) {
		Element bouton = article.selectFirst("a.bouton[href]");
		return bouton != null && !bouton.absUrl("href").isEmpty() ? bouton.absUrl("href") : premierLien(article);
	}

	private static Double nombre(String texte) {
		try {
			return texte == null || texte.isBlank() ? null : Double.valueOf(texte.trim().replace(',', '.'));
		} catch (NumberFormatException e) {
			return null;
		}
	}

	/** Pages quelconques : chaque titre, élément de liste ou lien de longueur raisonnable est un candidat. */
	private List<AppelDetecte> lectureGenerique(Document page) {
		List<AppelDetecte> appels = new ArrayList<>();
		for (Element element : page.select("h1, h2, h3, h4, li, a")) {
			String texte = element.text().trim();
			if (texte.length() < TITRE_MIN || texte.length() > TITRE_MAX) {
				continue;
			}
			appels.add(AppelDetecte.simple(couper(texte), premierLien(element), dateFr(texte), null, texte));
		}
		return appels;
	}

	/** Lien absolu de l'élément lui-même (balise a) ou du premier lien qu'il contient. */
	private static String premierLien(Element element) {
		Element lien = "a".equals(element.tagName()) ? element : element.selectFirst("a[href]");
		if (lien == null) {
			return null;
		}
		String absolu = lien.absUrl("href");
		return absolu.isEmpty() ? null : absolu;
	}

	private static LocalDate dateIso(String texte) {
		try {
			return LocalDate.parse(texte.trim());
		} catch (DateTimeParseException e) {
			return null;
		}
	}

	/** Première date « jj/mm/aaaa » du texte, ex. « Date limite : 15/07/2026 ». */
	private static LocalDate dateFr(String texte) {
		Matcher matcher = DATE_FR.matcher(texte);
		if (!matcher.find()) {
			return null;
		}
		try {
			return LocalDate.parse(matcher.group(), FORMAT_DATE_FR);
		} catch (DateTimeParseException e) {
			return null;
		}
	}

	private static String couper(String titre) {
		String propre = titre.replaceAll("\\s+", " ").trim();
		return propre.length() <= TITRE_MAX ? propre : propre.substring(0, TITRE_MAX);
	}

	/** « Mastère » et « MASTERE » deviennent « mastere » : la comparaison ignore majuscules et accents. */
	static String normaliser(String texte) {
		return Libelles.cle(texte);
	}
}
