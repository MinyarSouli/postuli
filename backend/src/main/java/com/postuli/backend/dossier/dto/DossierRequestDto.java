package com.postuli.backend.dossier.dto;

import java.time.LocalDate;
import java.time.Year;
import java.util.List;

import com.postuli.backend.offre.TypeOffre;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Corps de PUT /api/v1/dossier. Tous les champs sont facultatifs (le dossier se remplit petit à petit) :
 * ce qui manque apparaît dans la complétude. Une valeur fournie doit en revanche être valable.
 * Les listes envoyées remplacent les anciennes ; une liste absente vaut une liste vide.
 */
public record DossierRequestDto(
		@Pattern(regexp = "\\d{8}", message = "doit contenir exactement 8 chiffres") String cin,
		@Past(message = "doit être dans le passé") LocalDate dateNaissance,
		@Size(max = 100, message = "100 caractères maximum") String lieuNaissance,
		@Size(max = 30, message = "30 caractères maximum") String telephone,
		@Size(max = 255, message = "255 caractères maximum") String adresse,
		@Size(max = 100, message = "100 caractères maximum") String bacSection,
		Integer bacAnnee,
		@DecimalMin(value = "0", message = "doit être entre 0 et 20")
		@DecimalMax(value = "20", message = "doit être entre 0 et 20") Double bacMoyenne,
		@Size(max = 255, message = "255 caractères maximum") String licence,
		@Size(max = 255, message = "255 caractères maximum") String parcours,
		@Size(max = 255, message = "255 caractères maximum") String etablissementOrigine,
		@DecimalMin(value = "0", message = "doit être entre 0 et 20")
		@DecimalMax(value = "20", message = "doit être entre 0 et 20") Double moyL1,
		@DecimalMin(value = "0", message = "doit être entre 0 et 20")
		@DecimalMax(value = "20", message = "doit être entre 0 et 20") Double moyL2,
		@DecimalMin(value = "0", message = "doit être entre 0 et 20")
		@DecimalMax(value = "20", message = "doit être entre 0 et 20") Double moyL3,
		@Size(max = 30, message = "30 caractères maximum") String mention,
		@Size(max = 30, message = "30 caractères maximum") String session,
		@PositiveOrZero(message = "ne peut pas être négatif") Integer nbRedoublements,
		Integer anneeObtention,
		List<@NotBlank(message = "ne peut pas contenir de valeur vide") String> domaines,
		List<@NotNull(message = "ne peut pas contenir de valeur vide") TypeOffre> typesSouhaites,
		List<@NotBlank(message = "ne peut pas contenir de valeur vide") String> villes) {

	/** Première année acceptée pour le bac et la licence. */
	private static final int ANNEE_MIN = 1990;

	@AssertTrue(message = "l'année du bac doit être entre 1990 et l'année en cours")
	public boolean isBacAnneeValide() {
		return anneeValide(bacAnnee);
	}

	@AssertTrue(message = "l'année d'obtention doit être entre 1990 et l'année en cours")
	public boolean isAnneeObtentionValide() {
		return anneeValide(anneeObtention);
	}

	private static boolean anneeValide(Integer annee) {
		return annee == null || (annee >= ANNEE_MIN && annee <= Year.now().getValue());
	}
}
