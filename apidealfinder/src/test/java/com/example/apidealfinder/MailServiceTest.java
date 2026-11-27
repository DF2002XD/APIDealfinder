package com.example.apidealfinder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.mockito.ArgumentCaptor;
import com.example.apidealfinder.config.RecuperacionProperties;
import com.example.apidealfinder.service.MailService;

class MailServiceTest {

	@Test
	void enviaCodigoEnElCorreoSinEnlaceDeRecuperacion() {
		JavaMailSender sender = mock(JavaMailSender.class);
		StaticListableBeanFactory beans = new StaticListableBeanFactory();
		beans.addBean("mailSender", sender);
		MailService correo = new MailService(beans.getBeanProvider(JavaMailSender.class),
			new RecuperacionProperties(10, false), "no-reply@example.com");

		correo.enviarRecuperacion("jugador@example.com", "042681");

		ArgumentCaptor<SimpleMailMessage> mensaje = ArgumentCaptor.forClass(SimpleMailMessage.class);
		verify(sender).send(mensaje.capture());
		assertThat(mensaje.getValue().getSubject()).contains("Código de recuperación");
		assertThat(mensaje.getValue().getText()).contains("042681").contains("10 minutos")
			.doesNotContain("http://", "https://", "dealfinder://");
	}
}
