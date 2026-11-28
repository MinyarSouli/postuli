package com.postuli.backend.dossier;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Écrit et efface les fichiers téléversés dans postuli.storage.dir (par défaut ./uploads).
 * Chaque dossier a son sous-dossier (dossier-5/) et chaque fichier un nom aléatoire (UUID) :
 * le nom choisi par l'étudiante n'est jamais utilisé sur le disque, donc aucun nom dangereux (« ../ »).
 */
@Slf4j
@Service
public class StockageService {

	private final Path racine;

	public StockageService(@Value("${postuli.storage.dir}") String dossierStockage) {
		this.racine = Path.of(dossierStockage).toAbsolutePath().normalize();
	}

	/**
	 * Enregistre le fichier et renvoie son chemin relatif à la racine (ex. « dossier-5/3f2a....pdf »),
	 * qui est gardé dans la colonne document.chemin.
	 */
	public String enregistrer(Long dossierId, MultipartFile fichier, String extension) {
		String chemin = "dossier-" + dossierId + "/" + UUID.randomUUID() + "." + extension;
		Path cible = racine.resolve(chemin);
		try (InputStream contenu = fichier.getInputStream()) {
			Files.createDirectories(cible.getParent());
			Files.copy(contenu, cible);
		} catch (IOException e) {
			throw new UncheckedIOException("Impossible d'enregistrer le fichier " + cible, e);
		}
		return chemin;
	}

	/** Efface le fichier s'il existe. Un échec est seulement noté dans les logs : la base reste la référence. */
	public void supprimer(String chemin) {
		Path fichier = racine.resolve(chemin).normalize();
		if (!fichier.startsWith(racine)) {
			log.warn("Chemin hors du dossier de stockage ignoré : {}", chemin);
			return;
		}
		try {
			Files.deleteIfExists(fichier);
		} catch (IOException e) {
			log.warn("Impossible d'effacer le fichier {}", fichier, e);
		}
	}
}
