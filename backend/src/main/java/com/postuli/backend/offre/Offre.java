package com.postuli.backend.offre;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.postuli.backend.dossier.TypeDocument;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

/**
 * Offre de mastère ou de cycle ingénieur, avec ses conditions d'admission, ses pièces demandées
 * et sa formule de score (lue par le juge de l'application).
 */
@Entity
@Table(name = "offre")
@Getter
@Setter
@NoArgsConstructor
public class Offre {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** Plusieurs offres pour un établissement (N–1). */
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "etablissement_id", nullable = false)
	private Etablissement etablissement;

	@Column(nullable = false)
	private String titre;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private TypeOffre type;

	@Column(nullable = false)
	private String domaine;

	/**
	 * Ville de l'offre (correctif 06), quand elle diffère de celle de l'établissement (ex. appel du faux site publié
	 * pour Sfax) ; null = ville de l'établissement. Les offres d'avant le correctif gardent donc leur ville.
	 */
	@Column(length = 100)
	private String ville;

	@Column(name = "nb_places")
	private Integer nbPlaces;

	@Column(name = "date_ouverture")
	private LocalDate dateOuverture;

	@Column(name = "date_limite")
	private LocalDate dateLimite;

	@Column(name = "lien_officiel")
	private String lienOfficiel;

	/**
	 * Coefficients du score, ex. {"moy_l1":1,"moy_l2":1,"moy_l3":2,"diviseur":4}.
	 * Stocké en jsonb sur PostgreSQL (JSON sur H2 pendant les tests).
	 */
	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "formule_score")
	private Map<String, Object> formuleScore = new LinkedHashMap<>();

	/** Score du dernier admis l'année précédente ; null si inconnu (« estimation indisponible »). */
	@Column(name = "seuil_annee_precedente")
	private Double seuilAnneePrecedente;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private StatutOffre statut = StatutOffre.A_VALIDER;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private SourceOffre source = SourceOffre.MANUELLE;

	@OneToMany(mappedBy = "offre", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<ConditionOffre> conditions = new ArrayList<>();

	@OneToMany(mappedBy = "offre", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<PieceRequise> piecesRequises = new ArrayList<>();

	@UpdateTimestamp
	@Column(name = "updated_at")
	private Instant updatedAt;

	/** La ville affichée et filtrée : celle de l'offre, sinon celle de l'établissement. */
	public String villeEffective() {
		return ville != null && !ville.isBlank() ? ville : etablissement.getVille();
	}

	/** Ajoute une condition en remplissant les deux côtés de la relation. */
	public void addCondition(ConditionOffre condition) {
		conditions.add(condition);
		condition.setOffre(this);
	}

	/** Ajoute une pièce demandée en remplissant les deux côtés de la relation. */
	public void addPieceRequise(TypeDocument typeDocument) {
		PieceRequise piece = new PieceRequise(typeDocument);
		piecesRequises.add(piece);
		piece.setOffre(this);
	}
}
