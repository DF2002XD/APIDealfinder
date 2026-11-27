package com.example.apidealfinder.security;

import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Lee la cabecera «Authorization: Bearer …» y, si la ficha es válida, identifica a la persona usuaria. */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

	private final JwtService jwtService;

	public JwtAuthenticationFilter(JwtService jwtService) {
		this.jwtService = jwtService;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String cabecera = request.getHeader(HttpHeaders.AUTHORIZATION);
		if (cabecera != null && cabecera.startsWith("Bearer ")) {
			jwtService.validar(cabecera.substring(7).trim()).ifPresent(usuario ->
				SecurityContextHolder.getContext().setAuthentication(
					new UsernamePasswordAuthenticationToken(usuario, null, List.of())));
		}
		chain.doFilter(request, response);
	}
}
