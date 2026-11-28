package com.postuli.backend.offre;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Établissement qui publie des offres (institut, faculté, école d'ingénieurs). */
@Entity
@Table(name = "etablissement")
@Getter
@Setter
@NoArgsConstructor
public class Etablissement {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String nom;

	@Column(nullable = false)
	private String ville;

	@Column(name = "site_web")
	private String siteWeb;

	public Etablissement(String nom, String ville, String siteWeb) {
		this.nom = nom;
		this.ville = ville;
		this.siteWeb = siteWeb;
	}
}
