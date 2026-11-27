package com.example.apidealfinder;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import com.example.apidealfinder.config.SecurityConfig;
import com.example.apidealfinder.controller.OfertaController;
import com.example.apidealfinder.dto.TiendaRespuesta;
import com.example.apidealfinder.security.JwtService;
import com.example.apidealfinder.service.OfertaService;

@WebMvcTest(OfertaController.class)
@Import(SecurityConfig.class)
class TiendaEndpointTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private OfertaService ofertas;

	@MockitoBean
	private JwtService jwtService;

	@Test
	void apiStoresEsPublicoYDevuelveLasTiendas() throws Exception {
		when(ofertas.tiendas()).thenReturn(List.of(new TiendaRespuesta("1", "Steam", true, null, null, null)));

		mockMvc.perform(get("/api/stores"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].nombre").value("Steam"));
		mockMvc.perform(get("/tiendas"))
			.andExpect(status().isOk());
	}

	@Test
	void lasOfertasSiguenRequiriendoAutenticacion() throws Exception {
		mockMvc.perform(get("/api/deals"))
			.andExpect(status().isUnauthorized());
	}
}
