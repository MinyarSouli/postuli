package com.postuli.backend.offre;

import com.postuli.backend.dossier.TypeDocument;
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

/** Pièce justificative demandée par une offre (comparée aux documents du dossier). */
@Entity
@Table(name = "piece_requise")
@Getter
@Setter
@NoArgsConstructor
public class PieceRequise {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "offre_id", nullable = false)
	private Offre offre;

	@Enumerated(EnumType.STRING)
	@Column(name = "type_document", nullable = false)
	private TypeDocument typeDocument;

	public PieceRequise(TypeDocument typeDocument) {
		this.typeDocument = typeDocument;
	}
}
