package com.postuli.backend.demosite.dto;

import com.postuli.backend.demosite.GouvernoratsTunisie;
import com.postuli.backend.demosite.SiteDemo;
import com.postuli.backend.dossier.TypeDocument;
import com.postuli.backend.offre.CibleCondition;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * Formulaire de /demo/admin pour publier un appel FICTIF sur l'un des deux sites.
 * Les valeurs par défaut (licences, moyenne minimale, pièces, formule, seuil) sont des valeurs de DÉMONSTRATION,
 * reprises d'aucun établissement réel.
 */
@Getter
@Setter
public class FormulaireAppel {

	@NotNull(message = "Choisis le site")
	private SiteDemo site = SiteDemo.ISET_A;

	@NotBlank(message = "Obligatoire")
	@Size(max = 255, message = "255 caractères maximum")
	private String titre;

	@NotBlank(message = "Obligatoire")
	@Size(max = 100, message = "100 caractères maximum")
	private String domaine = "informatique";

	@NotBlank(message = "Obligatoire")
	@Size(max = 100, message = "100 caractères maximum")
	private String typeFormation = "Mastère professionnel";

	/** Gouvernorat de la formation (correctif 06), Tunis par défaut. */
	private String ville = GouvernoratsTunisie.PAR_DEFAUT;

	@NotNull(message = "Obligatoire")
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate dateLimite;

	@Size(max = 2000, message = "2000 caractères maximum")
	private String description;

	/** Licences acceptées, une par ligne. */
	@NotBlank(message = "Indique au moins une licence acceptée")
	@Size(max = 2000, message = "2000 caractères maximum")
	private String licences = "Licence technologie informatique\nLicence en sciences de l'informatique";

	@DecimalMin(value = "0", message = "Entre 0 et 20")
	@DecimalMax(value = "20", message = "Entre 0 et 20")
	private Double moyenneMin = 10.0;

	@NotNull(message = "Obligatoire")
	private CibleCondition cibleMoyenne = CibleCondition.MOY_GENERALE;

	@Min(value = 0, message = "0 au minimum")
	@Max(value = 10, message = "10 au maximum")
	private Integer redoublementsMax = 1;

	private List<TypeDocument> pieces = new ArrayList<>(List.of(
			TypeDocument.CIN, TypeDocument.RELEVE_L1, TypeDocument.RELEVE_L2, TypeDocument.RELEVE_L3, TypeDocument.CV));

	@DecimalMin(value = "0", message = "0 au minimum")
	@DecimalMax(value = "10", message = "10 au maximum")
	private Double coefL1 = 1.0;

	@DecimalMin(value = "0", message = "0 au minimum")
	@DecimalMax(value = "10", message = "10 au maximum")
	private Double coefL2 = 1.0;

	@DecimalMin(value = "0", message = "0 au minimum")
	@DecimalMax(value = "10", message = "10 au maximum")
	private Double coefL3 = 2.0;

	@DecimalMin(value = "0", message = "Entre 0 et 20")
	@DecimalMax(value = "20", message = "Entre 0 et 20")
	private Double seuilAnneePrecedente = 12.0;

	/** La ville doit être un des 24 gouvernorats. */
	@AssertTrue(message = "Choisis un gouvernorat de la liste")
	public boolean isVilleValide() {
		return ville != null && GouvernoratsTunisie.LISTE.contains(ville);
	}

	/** Les licences saisies, sans lignes vides ni espaces autour. */
	public List<String> listeLicences() {
		return licences == null ? List.of()
				: Arrays.stream(licences.split("\\R")).map(String::trim).filter(ligne -> !ligne.isEmpty()).distinct().toList();
	}
}
