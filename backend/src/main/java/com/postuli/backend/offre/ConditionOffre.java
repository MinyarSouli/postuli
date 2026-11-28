package com.postuli.backend.offre;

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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Une condition d'admission d'une offre. Une ligne par valeur acceptée (section 10) :
 * trois licences acceptées = trois lignes LICENCE_ACCEPTEE.
 */
@Entity
@Table(name = "condition_offre")
@Getter
@Setter
@NoArgsConstructor
public class ConditionOffre {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "offre_id", nullable = false)
	private Offre offre;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private TypeCondition type;

	/** Valeur attendue, en texte : un nom de licence, une année, un nombre de redoublements, une moyenne. */
	@Column(nullable = false)
	private String valeur;

	/** Rempli uniquement pour MOYENNE_MIN : la moyenne à comparer. */
	@Enumerated(EnumType.STRING)
	private CibleCondition cible;

	public ConditionOffre(TypeCondition type, String valeur, CibleCondition cible) {
		this.type = type;
		this.valeur = valeur;
		this.cible = cible;
	}
}
