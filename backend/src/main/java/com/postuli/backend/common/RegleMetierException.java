package com.postuli.backend.common;

/**
 * Levée quand une demande valable sur la forme viole une règle métier (offre fermée, date limite dépassée,
 * changement de statut interdit...) ; devient 422 REGLE_METIER.
 */
public class RegleMetierException extends RuntimeException {

	public RegleMetierException(String message) {
		super(message);
	}
}
