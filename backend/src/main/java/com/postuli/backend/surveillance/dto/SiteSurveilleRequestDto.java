package com.postuli.backend.surveillance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Corps de POST /api/v1/admin/sites (BF20) : la page à surveiller et les mots qui signalent un appel. */
public record SiteSurveilleRequestDto(
		@NotNull(message = "est obligatoire") Long etablissementId,
		@NotBlank(message = "est obligatoire")
		@Size(max = 255, message = "255 caractères maximum")
		@Pattern(regexp = "https?://\\S+", message = "doit commencer par http:// ou https://") String url,
		@NotEmpty(message = "doit contenir au moins un mot-clé")
		List<@NotBlank(message = "ne peut pas contenir de mot vide") String> motsCles,
		Boolean actif) {
}
