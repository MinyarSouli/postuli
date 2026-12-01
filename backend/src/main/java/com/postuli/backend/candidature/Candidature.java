package com.postuli.backend.candidature;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import com.postuli.backend.etudiant.Etudiant;
import com.postuli.backend.offre.Offre;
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
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

/**
 * Candidature d'une étudiante à une offre. Une seule candidature par couple (étudiante, offre).
 * Elle garde une copie du dossier tel qu'il était au moment de postuler (BF8).
 */
@Entity
@Table(name = "candidature",
		uniqueConstraints = @UniqueConstraint(name = "uk_candidature_etudiant_offre",
				columnNames = {"etudiant_id", "offre_id"}))
@Getter
@Setter
@NoArgsConstructor
public class Candidature {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "etudiant_id", nullable = false)
	private Etudiant etudiant;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "offre_id", nullable = false)
	private Offre offre;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private StatutCandidature statut = StatutCandidature.A_ENVOYER;

	/** Score calculé par le juge de l'application, enregistré sans être recalculé (section 10). */
	@Column(name = "score_calcule")
	private Double scoreCalcule;

	/** Copie du dossier au moment de postuler (jsonb). */
	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "dossier_snapshot")
	private Map<String, Object> dossierSnapshot = new LinkedHashMap<>();

	@Column(name = "date_envoi")
	private Instant dateEnvoi;

	/** Numéro de dossier donné par le faux site à l'envoi automatique (ex. ISETB-7KQ2ZD), correctif 06. */
	@Column(name = "numero_dossier", length = 20)
	private String numeroDossier;

	/** Date de la décision de l'établissement (acceptée, refusée, liste d'attente) lue par le surveillant. */
	@Column(name = "date_decision")
	private Instant dateDecision;

	@UpdateTimestamp
	@Column(name = "updated_at")
	private Instant updatedAt;
}
