package com.example.apidealfinder.config;

import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TomcatConfig {

	@Bean
	WebServerFactoryCustomizer<TomcatServletWebServerFactory> maxLocaleCountCustomizer() {
		return factory -> factory.addConnectorCustomizers(connector -> connector.setMaxLocaleCount(20));
	}
}
