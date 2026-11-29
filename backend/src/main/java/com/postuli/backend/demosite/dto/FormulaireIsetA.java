package com.postuli.backend.demosite.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * Formulaire de candidature d'ISET Démo A. Mêmes informations que celui d'ISET Démo B, mais avec d'autres
 * noms de champs (nom / nomFamille, email / courriel...) : c'est ce que le remplissage automatique devra gérer.
 */
@Getter
@Setter
public class FormulaireIsetA {

	@NotNull(message = "Choisis un appel")
	private Long appelId;

	@NotBlank(message = "Obligatoire")
	private String nom;

	@NotBlank(message = "Obligatoire")
	private String prenom;

	@NotBlank(message = "Obligatoire")
	@Email(message = "Adresse email invalide")
	private String email;

	@NotBlank(message = "Obligatoire")
	@Pattern(regexp = "\\d{8}", message = "8 chiffres")
	private String cin;

	@NotNull(message = "Obligatoire")
	@Past(message = "Date dans le passé")
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate dateNaissance;

	@NotBlank(message = "Obligatoire")
	private String telephone;

	@NotBlank(message = "Obligatoire")
	private String licence;

	@DecimalMin(value = "0", message = "Entre 0 et 20")
	@DecimalMax(value = "20", message = "Entre 0 et 20")
	private Double moyenneL1;

	@DecimalMin(value = "0", message = "Entre 0 et 20")
	@DecimalMax(value = "20", message = "Entre 0 et 20")
	private Double moyenneL2;

	@NotNull(message = "Obligatoire")
	@DecimalMin(value = "0", message = "Entre 0 et 20")
	@DecimalMax(value = "20", message = "Entre 0 et 20")
	private Double moyenneL3;

	/** Les champs saisis, avec les noms du formulaire, dans l'ordre de la page (enregistrés tels quels). */
	public Map<String, Object> enDonnees() {
		Map<String, Object> donnees = new LinkedHashMap<>();
		donnees.put("nom", nom.trim());
		donnees.put("prenom", prenom.trim());
		donnees.put("email", email.trim());
		donnees.put("cin", cin);
		donnees.put("dateNaissance", dateNaissance.toString());
		donnees.put("telephone", telephone.trim());
		donnees.put("licence", licence.trim());
		donnees.put("moyenneL1", moyenneL1);
		donnees.put("moyenneL2", moyenneL2);
		donnees.put("moyenneL3", moyenneL3);
		return donnees;
	}
}
