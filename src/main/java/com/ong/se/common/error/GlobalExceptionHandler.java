// Classe Java GlobalExceptionHandler du backend S&E.
package com.ong.se.common.error;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.http.converter.HttpMessageNotReadableException;

import com.ong.se.common.web.RequestContext;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
	private static final String VALIDATION_DETAIL = "Un ou plusieurs champs sont invalides.";

	private final ProblemDetailsFactory factory;

	public GlobalExceptionHandler(ProblemDetailsFactory factory) {
		this.factory = factory;
	}

	@ExceptionHandler(ApiException.class)
	public ResponseEntity<ProblemDetail> handleApiException(ApiException ex) {
		return factory.response(ex.errorCode(), ex.getMessage(), ex.fieldErrors());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ProblemDetail> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
		return factory.response(ErrorCode.VALIDATION_ERROR, VALIDATION_DETAIL, toFieldErrors(ex.getBindingResult().getFieldErrors()));
	}

	@ExceptionHandler(BindException.class)
	public ResponseEntity<ProblemDetail> handleBindException(BindException ex) {
		return factory.response(ErrorCode.VALIDATION_ERROR, VALIDATION_DETAIL, toFieldErrors(ex.getBindingResult().getFieldErrors()));
	}

	@ExceptionHandler(HandlerMethodValidationException.class)
	public ResponseEntity<ProblemDetail> handleHandlerMethodValidation(HandlerMethodValidationException ex) {
		List<FieldErrorItem> fieldErrors = new ArrayList<>();
		ex.getParameterValidationResults().forEach(result -> {
			String field = result.getMethodParameter().getParameterName();
			result.getResolvableErrors().forEach(error ->
					fieldErrors.add(new FieldErrorItem(field, "INVALID", error.getDefaultMessage())));
		});
		return factory.response(ErrorCode.VALIDATION_ERROR, VALIDATION_DETAIL, List.copyOf(fieldErrors));
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ProblemDetail> handleConstraintViolation(ConstraintViolationException ex) {
		List<FieldErrorItem> fieldErrors = ex.getConstraintViolations().stream()
				.map(this::toFieldError)
				.toList();
		return factory.response(ErrorCode.VALIDATION_ERROR, VALIDATION_DETAIL, fieldErrors);
	}

	@ExceptionHandler(MissingServletRequestParameterException.class)
	public ResponseEntity<ProblemDetail> handleMissingParameter(MissingServletRequestParameterException ex) {
		FieldErrorItem error = new FieldErrorItem(ex.getParameterName(), "REQUIRED", "Paramètre obligatoire manquant");
		return factory.response(ErrorCode.VALIDATION_ERROR, VALIDATION_DETAIL, List.of(error));
	}

	@ExceptionHandler(MissingServletRequestPartException.class)
	public ResponseEntity<ProblemDetail> handleMissingPart(MissingServletRequestPartException ex) {
		FieldErrorItem error = new FieldErrorItem(ex.getRequestPartName(), "REQUIRED", "Partie de requete obligatoire manquante");
		return factory.response(ErrorCode.VALIDATION_ERROR, VALIDATION_DETAIL, List.of(error));
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ProblemDetail> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
		FieldErrorItem error = new FieldErrorItem(ex.getName(), "INVALID", "Valeur invalide");
		return factory.response(ErrorCode.VALIDATION_ERROR, VALIDATION_DETAIL, List.of(error));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ProblemDetail> handleUnreadableMessage(HttpMessageNotReadableException ex) {
		return factory.response(ErrorCode.BAD_REQUEST, "Le corps de la requête est illisible ou mal formé.", null);
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ProblemDetail> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
		return factory.response(ErrorCode.METHOD_NOT_ALLOWED, "Méthode HTTP non autorisée pour cette ressource.", null);
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<ProblemDetail> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex) {
		return factory.response(ErrorCode.UNSUPPORTED_MEDIA_TYPE, "Type de média non pris en charge.", null);
	}

	@ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
	public ResponseEntity<ProblemDetail> handleMediaTypeNotAcceptable(HttpMediaTypeNotAcceptableException ex) {
		return factory.response(ErrorCode.NOT_ACCEPTABLE, "Format de réponse non acceptable.", null);
	}

	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<ProblemDetail> handleMaxUploadSize(MaxUploadSizeExceededException ex) {
		return factory.response(ErrorCode.PAYLOAD_TOO_LARGE, "La charge utile dépasse la taille autorisée.", null);
	}

	@ExceptionHandler({ NoResourceFoundException.class, NoHandlerFoundException.class })
	public ResponseEntity<ProblemDetail> handleNotFound(Exception ex) {
		return factory.response(ErrorCode.NOT_FOUND, "Ressource introuvable.", null);
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ProblemDetail> handleAccessDenied(AccessDeniedException ex) {
		return factory.response(ErrorCode.ACCESS_DENIED, "Accès refusé.", null);
	}

	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<ProblemDetail> handleAuthentication(AuthenticationException ex) {
		return factory.response(ErrorCode.UNAUTHENTICATED, "Authentification requise ou jeton invalide.", null);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ProblemDetail> handleUnexpected(Exception ex) {
		log.error("Erreur interne non gérée [requestId={}]", RequestContext.requestId(), ex);
		return factory.response(ErrorCode.INTERNAL_ERROR, "Une erreur interne est survenue.", null);
	}

	private List<FieldErrorItem> toFieldErrors(List<FieldError> errors) {
		return errors.stream()
				.map(error -> new FieldErrorItem(
						error.getField(),
						error.getCode() != null ? error.getCode() : "INVALID",
						error.getDefaultMessage()))
				.toList();
	}

	private FieldErrorItem toFieldError(ConstraintViolation<?> violation) {
		String path = violation.getPropertyPath().toString();
		String field = path.contains(".") ? path.substring(path.lastIndexOf('.') + 1) : path;
		return new FieldErrorItem(field, "INVALID", violation.getMessage());
	}
}
