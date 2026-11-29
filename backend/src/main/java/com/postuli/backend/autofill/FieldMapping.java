package com.postuli.backend.autofill;

import com.postuli.backend.surveillance.SiteSurveille;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Correspondance entre un champ du formulaire d'un site et un champ du dossier
 * (ex. « num_cin » ↔ « cin »), utilisée par le remplissage automatique (phase 17).
 */
@Entity
@Table(name = "field_mapping")
@Getter
@Setter
@NoArgsConstructor
public class FieldMapping {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "site_id", nullable = false)
	private SiteSurveille site;

	@Column(name = "champ_site", nullable = false)
	private String champSite;

	@Column(name = "champ_dossier", nullable = false)
	private String champDossier;

	public FieldMapping(SiteSurveille site, String champSite, String champDossier) {
		this.site = site;
		this.champSite = champSite;
		this.champDossier = champDossier;
	}
}
