package com.ong.se.identity.infrastructure.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Component;

/**
 * Envoi SMTP du lien de réinitialisation.
 *
 * <p>Le message contient le jeton (c'est le canal de livraison prévu par le
 * catalogue) mais <strong>aucun</strong> n'est journalisé : seuls le
 * destinataire et le résultat de l'envoi apparaissent en trace. En cas d'échec
 * SMTP, une exception est propagée et l'endpoint répond 503.</p>
 */
@Component
public class SmtpPasswordResetMailer implements PasswordResetMailer {

	private static final Logger log = LoggerFactory.getLogger(SmtpPasswordResetMailer.class);

	private final MailProperties properties;

	public SmtpPasswordResetMailer(MailProperties properties) {
		this.properties = properties;
	}

	@Override
	public boolean isSendable() {
		return properties.isSendable();
	}

	@Override
	public void sendResetLink(String toEmail, String rawToken) {
		if (!properties.isSendable()) {
			throw new IllegalStateException("Canal d'email non configuré");
		}
		JavaMailSenderImpl sender = new JavaMailSenderImpl();
		sender.setHost(properties.getHost());
		sender.setPort(properties.getPort());
		if (properties.getUsername() != null && !properties.getUsername().isBlank()) {
			sender.setUsername(properties.getUsername());
			sender.setPassword(properties.getPassword());
		}

		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(properties.getFrom());
		message.setTo(toEmail);
		message.setSubject("Réinitialisation de votre mot de passe");
		message.setText("""
				Bonjour,

				Une demande de réinitialisation de mot de passe a été effectuée pour votre compte.

				Lien (valable une durée limitée, usage unique) :
				%s?token=%s

				Si vous n'êtes pas à l'origine de cette demande, ignorez ce message : votre mot de passe reste inchangé.
				"""
				.formatted(properties.getResetBaseUrl(), rawToken));

		sender.send(message);
		// Aucun destinataire ni jeton en trace : le contexte MDC porte déjà le requestId.
		log.info("Email de réinitialisation envoyé");
	}
}
