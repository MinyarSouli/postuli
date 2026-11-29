package com.postuli.backend.common;

import java.util.stream.Collectors;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Intercepte les exceptions levées par les contrôleurs et les transforme en {@link ApiError}.
 * Ainsi, toutes les erreurs de l'API ont le même format JSON, quel que soit l'endroit où elles naissent.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

	/** Un champ annoté (@NotBlank, @Email...) ne respecte pas sa règle, lors d'un appel avec @Valid. */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex) {
		String message = ex.getBindingResult().getFieldErrors().stream()
				.map(erreur -> erreur.getField() + " : " + erreur.getDefaultMessage())
				.collect(Collectors.joining(" ; "));
		return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message);
	}

	/** Le corps de la requête n'est pas un JSON lisible (virgule oubliée, mauvais type...). */
	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ApiError> handleUnreadable(HttpMessageNotReadableException ex) {
		return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Le corps de la requête est illisible ou mal formé.");
	}

	/** Un paramètre d'URL n'a pas le bon type (ex. ?type=LICENCE, ou /offres/abc au lieu d'un nombre). */
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
		return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
				"Valeur invalide pour le paramètre « " + ex.getName() + " » : " + ex.getValue() + ".");
	}

	/** Un paramètre obligatoire manque : champ « type » ou partie « fichier » d'un téléversement. */
	@ExceptionHandler({MissingServletRequestParameterException.class, MissingServletRequestPartException.class})
	public ResponseEntity<ApiError> handleParametreManquant(Exception ex) {
		String nom = ex instanceof MissingServletRequestParameterException parametre
				? parametre.getParameterName()
				: ((MissingServletRequestPartException) ex).getRequestPartName();
		return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Le paramètre « " + nom + " » est obligatoire.");
	}

	/** Fichier téléversé refusé par le service : vide, trop gros ou format non accepté pour ce type de pièce. */
	@ExceptionHandler(FichierInvalideException.class)
	public ResponseEntity<ApiError> handleFichierInvalide(FichierInvalideException ex) {
		return build(HttpStatus.BAD_REQUEST, "FICHIER_INVALIDE", ex.getMessage());
	}

	/** Fichier de plus de 5 Mo, arrêté par Spring avant même d'arriver au contrôleur (spring.servlet.multipart). */
	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<ApiError> handleFichierTropGros(MaxUploadSizeExceededException ex) {
		return build(HttpStatus.BAD_REQUEST, "FICHIER_INVALIDE", "Le fichier dépasse la taille maximale de 5 Mo.");
	}

	/** Requête de téléversement qui n'est pas en multipart/form-data, ou mal découpée. */
	@ExceptionHandler(MultipartException.class)
	public ResponseEntity<ApiError> handleMultipart(MultipartException ex) {
		return build(HttpStatus.BAD_REQUEST, "FICHIER_INVALIDE",
				"Le téléversement doit être envoyé en multipart/form-data avec les parties « type » et « fichier ».");
	}

	/** Une ressource demandée (offre, document...) n'existe pas. */
	@ExceptionHandler(RessourceIntrouvableException.class)
	public ResponseEntity<ApiError> handleRessourceIntrouvable(RessourceIntrouvableException ex) {
		return build(HttpStatus.NOT_FOUND, "INTROUVABLE", ex.getMessage());
	}

	/** Création impossible car la donnée existe déjà (ex. email déjà utilisé). */
	@ExceptionHandler(ConflitException.class)
	public ResponseEntity<ApiError> handleConflit(ConflitException ex) {
		return build(HttpStatus.CONFLICT, "CONFLIT", ex.getMessage());
	}

	/** Demande correcte sur la forme, mais contraire à une règle métier (offre fermée, statut interdit...). */
	@ExceptionHandler(RegleMetierException.class)
	public ResponseEntity<ApiError> handleRegleMetier(RegleMetierException ex) {
		return build(HttpStatus.UNPROCESSABLE_CONTENT, "REGLE_METIER", ex.getMessage());
	}

	/** Le site surveillé ne répond pas (scan immédiat, phase 15) : 502, la faute n'est pas celle du client. */
	@ExceptionHandler(SiteInjoignableException.class)
	public ResponseEntity<ApiError> handleSiteInjoignable(SiteInjoignableException ex) {
		return build(HttpStatus.BAD_GATEWAY, "SITE_INJOIGNABLE", ex.getMessage());
	}

	/** L'envoi automatique sur le faux site a échoué (phase 17) : 502, la faute n'est pas celle du client. */
	@ExceptionHandler(EnvoiAutomatiqueException.class)
	public ResponseEntity<ApiError> handleEnvoiAutomatique(EnvoiAutomatiqueException ex) {
		return build(HttpStatus.BAD_GATEWAY, "ENVOI_IMPOSSIBLE", ex.getMessage());
	}

	/**
	 * Filet de sécurité : une contrainte de la base (ex. candidature unique par offre) refuse l'écriture,
	 * par exemple quand deux requêtes identiques arrivent en même temps.
	 */
	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<ApiError> handleIntegrite(DataIntegrityViolationException ex) {
		log.warn("Contrainte de la base violée : {}", ex.getMostSpecificCause().getMessage());
		return build(HttpStatus.CONFLICT, "CONFLIT", "Cette donnée existe déjà.");
	}

	/**
	 * Identifiants incorrects à la connexion (BadCredentialsException), ou route protégée appelée
	 * sans jeton valide (transmis par SecurityConfig).
	 */
	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<ApiError> handleNonAuthentifie(AuthenticationException ex) {
		String message = ex instanceof BadCredentialsException
				? ex.getMessage()
				: "Authentification requise : jeton absent, invalide ou expiré.";
		return build(HttpStatus.UNAUTHORIZED, "NON_AUTHENTIFIE", message);
	}

	/** Utilisatrice connectée, mais sans le rôle demandé (ex. étudiante sur une route /admin). */
	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ApiError> handleAccesRefuse(AccessDeniedException ex) {
		return build(HttpStatus.FORBIDDEN, "ACCES_REFUSE", "Cette action est réservée à l'administrateur.");
	}

	/** Aucune route ne correspond à l'URL demandée. */
	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ApiError> handleNotFound(NoResourceFoundException ex) {
		return build(HttpStatus.NOT_FOUND, "INTROUVABLE", "Aucune ressource à l'adresse /" + ex.getResourcePath() + ".");
	}

	/** La route existe, mais pas avec cette méthode HTTP (ex. POST au lieu de GET). */
	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ApiError> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex) {
		return build(HttpStatus.METHOD_NOT_ALLOWED, "METHODE_NON_AUTORISEE",
				"La méthode " + ex.getMethod() + " n'est pas autorisée sur cette adresse.");
	}

	/** Toute autre erreur : on la note dans les logs, et on ne montre pas les détails techniques au client. */
	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiError> handleUnexpected(Exception ex) {
		log.error("Erreur inattendue", ex);
		return build(HttpStatus.INTERNAL_SERVER_ERROR, "ERREUR_INTERNE", "Une erreur inattendue est survenue.");
	}

	private ResponseEntity<ApiError> build(HttpStatus status, String code, String message) {
		return ResponseEntity.status(status).body(ApiError.of(status.value(), code, message));
	}
}
