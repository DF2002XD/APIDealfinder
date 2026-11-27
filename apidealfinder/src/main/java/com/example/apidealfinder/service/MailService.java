package com.example.apidealfinder.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import com.example.apidealfinder.config.RecuperacionProperties;

@Service
public class MailService {

	private static final Logger log = LoggerFactory.getLogger(MailService.class);

	private final ObjectProvider<JavaMailSender> emisor;
	private final RecuperacionProperties propiedades;
	private final String remitente;

	public MailService(ObjectProvider<JavaMailSender> emisor, RecuperacionProperties propiedades,
			@Value("${app.correo.remitente}") String remitente) {
		this.emisor = emisor;
		this.propiedades = propiedades;
		this.remitente = remitente;
	}

	/** Nunca lanza excepciones: así la respuesta no revela si el correo existe o no. */
	public void enviarRecuperacion(String destino, String codigo) {
		if (propiedades.registrarCodigoEnLog()) {
			log.info("[DESARROLLO] Código de recuperación para {}: {}", destino, codigo);
		}
		JavaMailSender sender = emisor.getIfAvailable();
		if (sender == null) {
			log.warn("No hay servidor de correo configurado (spring.mail.host): no se envía el mensaje");
			return;
		}
		try {
			SimpleMailMessage mensaje = new SimpleMailMessage();
			mensaje.setFrom(remitente);
			mensaje.setTo(destino);
			mensaje.setSubject("DealFinder PC · Código de recuperación");
			mensaje.setText("Se ha solicitado restablecer la contraseña de la cuenta.\n\n"
				+ "Tu código de recuperación es: " + codigo + "\n\n"
				+ "El código caduca en " + propiedades.minutos() + " minutos, solo puede usarse una vez "
				+ "y queda bloqueado tras cinco intentos fallidos. "
				+ "Si no se solicitó el cambio, este mensaje puede ignorarse.");
			sender.send(mensaje);
		} catch (Exception e) {
			log.error("No se pudo enviar el correo de recuperación", e);
		}
	}
}
