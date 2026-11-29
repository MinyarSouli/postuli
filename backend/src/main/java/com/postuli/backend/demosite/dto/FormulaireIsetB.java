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
 * Formulaire de candidature d'ISET Démo B : les mêmes informations qu'ISET Démo A, sous d'autres noms
 * (nomFamille, prenomCandidat, courriel, numCin, naissance, tel, diplome, moy1, moy2, moy3, formationId).
 */
@Getter
@Setter
public class FormulaireIsetB {

	@NotNull(message = "Choisis une formation")
	private Long formationId;

	@NotBlank(message = "Champ requis")
	private String nomFamille;

	@NotBlank(message = "Champ requis")
	private String prenomCandidat;

	@NotBlank(message = "Champ requis")
	@Email(message = "Courriel invalide")
	private String courriel;

	@NotBlank(message = "Champ requis")
	@Pattern(regexp = "\\d{8}", message = "Numéro de CIN : 8 chiffres")
	private String numCin;

	@NotNull(message = "Champ requis")
	@Past(message = "Date dans le passé")
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate naissance;

	@NotBlank(message = "Champ requis")
	private String tel;

	@NotBlank(message = "Champ requis")
	private String diplome;

	@DecimalMin(value = "0", message = "Note sur 20")
	@DecimalMax(value = "20", message = "Note sur 20")
	private Double moy1;

	@DecimalMin(value = "0", message = "Note sur 20")
	@DecimalMax(value = "20", message = "Note sur 20")
	private Double moy2;

	@NotNull(message = "Champ requis")
	@DecimalMin(value = "0", message = "Note sur 20")
	@DecimalMax(value = "20", message = "Note sur 20")
	private Double moy3;

	/** Les champs saisis, avec les noms de CE formulaire. */
	public Map<String, Object> enDonnees() {
		Map<String, Object> donnees = new LinkedHashMap<>();
		donnees.put("nomFamille", nomFamille.trim());
		donnees.put("prenomCandidat", prenomCandidat.trim());
		donnees.put("courriel", courriel.trim());
		donnees.put("numCin", numCin);
		donnees.put("naissance", naissance.toString());
		donnees.put("tel", tel.trim());
		donnees.put("diplome", diplome.trim());
		donnees.put("moy1", moy1);
		donnees.put("moy2", moy2);
		donnees.put("moy3", moy3);
		return donnees;
	}
}
