package com.postuli.backend.demosite.dto;

import com.postuli.backend.demosite.SiteDemo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

/** Formulaire de /demo/admin pour publier un appel FICTIF sur l'un des deux sites. */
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

	@NotNull(message = "Obligatoire")
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate dateLimite;

	@Size(max = 2000, message = "2000 caractères maximum")
	private String description;
}
