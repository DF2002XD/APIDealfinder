package com.example.apidealfinder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import com.example.apidealfinder.config.SecurityConfig;
import com.example.apidealfinder.controller.AuthController;
import com.example.apidealfinder.security.JwtService;
import com.example.apidealfinder.service.AuthService;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthRecoveryEndpointTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AuthService auth;

	@MockitoBean
	private JwtService jwtService;

	@Test
	void recoverEsPublico() throws Exception {
		mockMvc.perform(post("/api/auth/recover")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"correo\":\"jugador@correo.com\"}"))
			.andExpect(status().isNoContent());
	}

	@Test
	void resetEsPublico() throws Exception {
		mockMvc.perform(post("/api/auth/reset")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"correo\":\"jugador@correo.com\",\"codigo\":\"123456\","
					+ "\"nuevaContrasena\":\"OtraContrasena456\"}"))
			.andExpect(status().isNoContent());
	}

	@Test
	void resetAceptaNombresDeCamposEnIngles() throws Exception {
		mockMvc.perform(post("/api/auth/reset")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"jugador@correo.com\",\"code\":\"123456\","
					+ "\"newPassword\":\"OtraContrasena456\"}"))
			.andExpect(status().isNoContent());
	}
}
