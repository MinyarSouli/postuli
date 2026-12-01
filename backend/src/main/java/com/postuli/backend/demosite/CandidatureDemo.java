package com.postuli.backend.demosite;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Une candidature reçue par le faux site. Les champs sont gardés tels qu'envoyés, avec LEURS noms
 * (différents entre ISET A et ISET B), dans une colonne JSON : la page de confirmation les réaffiche.
 */
@Entity
@Table(name = "demo_candidature")
@Getter
@Setter
@NoArgsConstructor
public class CandidatureDemo {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private SiteDemo site;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "appel_id", nullable = false)
	private AppelDemo appel;

	/** Numéro de dossier donné au candidat, ex. « ISETA-7KQ2ZD ». */
	@Column(nullable = false, unique = true, length = 20)
	private String numero;

	/** Champs reçus : nom du champ du formulaire → valeur saisie. */
	@JdbcTypeCode(SqlTypes.JSON)
	@Column(nullable = false)
	private Map<String, Object> donnees = new LinkedHashMap<>();

	@Column(name = "recue_le", nullable = false)
	private Instant recueLe;

	/** Décision de l'établissement (correctif 06) ; null tant qu'elle n'est pas prise. */
	@Enumerated(EnumType.STRING)
	@Column(length = 20)
	private DecisionDemo decision;

	@Column(name = "decide_le")
	private Instant decideLe;

	public CandidatureDemo(SiteDemo site, AppelDemo appel, String numero, Map<String, Object> donnees) {
		this.site = site;
		this.appel = appel;
		this.numero = numero;
		this.donnees = new LinkedHashMap<>(donnees);
		this.recueLe = Instant.now();
	}
}
