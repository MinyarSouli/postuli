package com.postuli.backend.surveillance;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
 * Deux façons de lire une page : la structure du faux site (article.appel, phase 14), sinon une lecture
 * générique des titres, éléments de liste et liens.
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

	/** Les appels de la page qui contiennent au moins un des mots-clés, sans doublon de titre. */
	public List<AppelDetecte> detecter(Document page, Collection<String> motsCles) {
		List<String> mots = motsCles.stream().map(ScraperService::normaliser).filter(mot -> !mot.isEmpty()).toList();
		List<AppelDetecte> candidats = page.select("article.appel").isEmpty() ? lectureGenerique(page) : lectureStructuree(page);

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

	/** Pages qui suivent la structure du faux site : un article.appel par appel, avec des classes stables. */
	private List<AppelDetecte> lectureStructuree(Document page) {
		List<AppelDetecte> appels = new ArrayList<>();
		for (Element article : page.select("article.appel")) {
			Element titre = article.selectFirst(".appel-titre, h1, h2, h3");
			if (titre == null) {
				continue;
			}
			Element temps = article.selectFirst("time.appel-date-limite[datetime], time[datetime]");
			Element domaine = article.selectFirst(".appel-domaine");
			appels.add(new AppelDetecte(
					couper(titre.text()),
					premierLien(article),
					temps == null ? null : dateIso(temps.attr("datetime")),
					domaine == null ? null : domaine.text().trim(),
					article.text()));
		}
		return appels;
	}

	/** Pages quelconques : chaque titre, élément de liste ou lien de longueur raisonnable est un candidat. */
	private List<AppelDetecte> lectureGenerique(Document page) {
		List<AppelDetecte> appels = new ArrayList<>();
		for (Element element : page.select("h1, h2, h3, h4, li, a")) {
			String texte = element.text().trim();
			if (texte.length() < TITRE_MIN || texte.length() > TITRE_MAX) {
				continue;
			}
			appels.add(new AppelDetecte(couper(texte), premierLien(element), dateFr(texte), null, texte));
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
		return Normalizer.normalize(texte == null ? "" : texte, Normalizer.Form.NFD)
				.replaceAll("\\p{M}+", "")
				.toLowerCase(Locale.ROOT)
				.replaceAll("\\s+", " ")
				.trim();
	}
}
