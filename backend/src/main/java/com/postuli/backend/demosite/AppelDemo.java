package com.postuli.backend.demosite;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Un appel à candidature publié sur le faux site (données FICTIVES, publiées depuis /demo/admin). */
@Entity
@Table(name = "demo_appel")
@Getter
@Setter
@NoArgsConstructor
public class AppelDemo {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private SiteDemo site;

	@Column(nullable = false)
	private String titre;

	@Column(nullable = false, length = 100)
	private String domaine;

	/** Texte libre, ex. « Mastère professionnel ». */
	@Column(name = "type_formation", nullable = false, length = 100)
	private String typeFormation;

	@Column(name = "date_limite", nullable = false)
	private LocalDate dateLimite;

	@Column(length = 2000)
	private String description;

	@Column(name = "publie_le", nullable = false)
	private Instant publieLe;

	public AppelDemo(SiteDemo site, String titre, String domaine, String typeFormation, LocalDate dateLimite,
			String description) {
		this.site = site;
		this.titre = titre;
		this.domaine = domaine;
		this.typeFormation = typeFormation;
		this.dateLimite = dateLimite;
		this.description = description;
		this.publieLe = Instant.now();
	}

	/** Un appel reste ouvert jusqu'au jour de sa date limite compris. */
	public boolean estOuvert(LocalDate aujourdhui) {
		return !dateLimite.isBefore(aujourdhui);
	}
}
