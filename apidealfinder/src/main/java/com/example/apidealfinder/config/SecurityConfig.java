package com.example.apidealfinder.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import com.example.apidealfinder.security.JwtAuthenticationFilter;
import com.example.apidealfinder.security.JwtService;
import jakarta.servlet.http.HttpServletResponse;

@Configuration
public class SecurityConfig {

	@Bean
	public SecurityFilterChain filterChain(HttpSecurity http, JwtService jwtService) throws Exception {
		http
			.csrf(AbstractHttpConfigurer::disable)
			.httpBasic(AbstractHttpConfigurer::disable)
			.formLogin(AbstractHttpConfigurer::disable)
			.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(a -> a
				.requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**", "/swagger-resources/**", "/webjars/**").permitAll()
				.requestMatchers("/auth/**", "/api/auth/**").permitAll()
				.requestMatchers(HttpMethod.GET, "/tiendas", "/api/stores").permitAll()
				.anyRequest().authenticated())
			.exceptionHandling(e -> e
				.authenticationEntryPoint((request, response, ex) ->
					escribirError(response, 401, "NO_AUTENTICADO", "Hay que iniciar sesión"))
				.accessDeniedHandler((request, response, ex) ->
					escribirError(response, 403, "PROHIBIDO", "No hay permiso para esta operación")))
			.addFilterBefore(new JwtAuthenticationFilter(jwtService), UsernamePasswordAuthenticationFilter.class);
		return http.build();
	}

	/** Contraseñas siempre con BCrypt: nunca se guardan en claro. */
	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	/** Evita que Spring cree un usuario por defecto con contraseña aleatoria. */
	@Bean
	public UserDetailsService userDetailsService() {
		return new InMemoryUserDetailsManager();
	}

	private static void escribirError(HttpServletResponse response, int estado, String codigo, String mensaje)
			throws IOException {
		response.setStatus(estado);
		response.setContentType("application/json;charset=UTF-8");
		response.getOutputStream().write(
			("{\"codigo\":\"" + codigo + "\",\"mensaje\":\"" + mensaje + "\"}").getBytes(StandardCharsets.UTF_8));
	}
}
