package com.postuli.backend.demosite;

import com.postuli.backend.dossier.TypeDocument;
import com.postuli.backend.offre.CibleCondition;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Un appel à candidature publié sur le faux site (données FICTIVES, publiées depuis /demo/admin).
 * Depuis le correctif 03, il porte aussi ses conditions d'admission, ses pièces demandées, sa formule de classement
 * et le seuil de l'année précédente : la page des appels les affiche et le surveillant les lit.
 * Tous ces champs sont facultatifs (null ou vide pour les appels publiés avant).
 */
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

	/** Gouvernorat de la formation (correctif 06) ; null pour les appels publiés avant. */
	@Column(length = 100)
	private String ville;

	/** Texte libre, ex. « Mastère professionnel ». */
	@Column(name = "type_formation", nullable = false, length = 100)
	private String typeFormation;

	@Column(name = "date_limite", nullable = false)
	private LocalDate dateLimite;

	@Column(length = 2000)
	private String description;

	@Column(name = "publie_le", nullable = false)
	private Instant publieLe;

	/** Licences acceptées (une valeur par ligne de la table demo_appel_licence). */
	@ElementCollection
	@CollectionTable(name = "demo_appel_licence", joinColumns = @JoinColumn(name = "appel_id"))
	@OrderColumn(name = "position")
	@Column(name = "licence", nullable = false)
	private List<String> licences = new ArrayList<>();

	@Column(name = "moyenne_min")
	private Double moyenneMin;

	/** Moyenne visée par moyenneMin (MOY_L3, MOY_GENERALE...). */
	@Enumerated(EnumType.STRING)
	@Column(name = "cible_moyenne", length = 20)
	private CibleCondition cibleMoyenne;

	@Column(name = "redoublements_max")
	private Integer redoublementsMax;

	@ElementCollection
	@CollectionTable(name = "demo_appel_piece", joinColumns = @JoinColumn(name = "appel_id"))
	@Enumerated(EnumType.STRING)
	@Column(name = "type_document", nullable = false, length = 20)
	private Set<TypeDocument> pieces = new LinkedHashSet<>();

	/** Coefficients de la formule : (L1 × coefL1 + L2 × coefL2 + L3 × coefL3) / somme des coefficients. */
	@Column(name = "coef_l1")
	private Double coefL1;

	@Column(name = "coef_l2")
	private Double coefL2;

	@Column(name = "coef_l3")
	private Double coefL3;

	@Column(name = "seuil_annee_precedente")
	private Double seuilAnneePrecedente;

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
