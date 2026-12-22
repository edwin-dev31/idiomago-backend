package com.linguanova.idiomago.config.security;

import com.linguanova.idiomago.config.jwt.JwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestRedirectFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

	private final JwtAuthenticationFilter jwtAuthFilter;
	private final MobileOAuth2ClientFilter mobileOAuth2ClientFilter;
	private final OAuth2AuthenticationSuccessHandler oAuth2SuccessHandler;
	private final String frontendBaseUrl;
	private final String corsAllowedOrigins;

	public SecurityConfig(
			JwtAuthenticationFilter jwtAuthFilter,
			MobileOAuth2ClientFilter mobileOAuth2ClientFilter,
			OAuth2AuthenticationSuccessHandler oAuth2SuccessHandler,
			@Value("${app.frontend.base-url:http://localhost:5173}") String frontendBaseUrl,
			@Value("${app.cors.allowed-origins:${app.frontend.base-url:http://localhost:5173}}") String corsAllowedOrigins) {
		this.jwtAuthFilter = jwtAuthFilter;
		this.mobileOAuth2ClientFilter = mobileOAuth2ClientFilter;
		this.oAuth2SuccessHandler = oAuth2SuccessHandler;
		this.frontendBaseUrl = frontendBaseUrl;
		this.corsAllowedOrigins = corsAllowedOrigins;
	}

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {
		return httpSecurity
			.csrf(csrf -> csrf.disable()) // NOSONAR S5870: Disabled because the application uses JWT in the Authorization header.
			.cors(cors -> cors.configurationSource(corsConfigurationSource()))
			.authorizeHttpRequests(request -> {
				request.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll();
				request.requestMatchers(HttpMethod.GET, "/", "/health", "/api/translations/**", "/api/explore/**", "/api/scenes/**").permitAll();
				request.requestMatchers(HttpMethod.POST, "/auth/login", "/auth/register").permitAll();
				request.requestMatchers(HttpMethod.GET, "/oauth2/**", "/login/oauth2/**").permitAll();
				request.requestMatchers(HttpMethod.GET, "/auth/verify-email**").permitAll();
				request.anyRequest().authenticated();
			})
			.exceptionHandling(ex -> ex
				.authenticationEntryPoint((request, response, authException) -> {
					response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
					response.setContentType(MediaType.APPLICATION_JSON_VALUE);
					response.getWriter().write("{\"message\":\"Unauthorized\"}");
				})
			)
			.oauth2Login(oauth -> oauth
				.successHandler(oAuth2SuccessHandler)
			)
			.addFilterBefore(mobileOAuth2ClientFilter, OAuth2AuthorizationRequestRedirectFilter.class)
			.addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
			.build();
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	public AuthenticationManager authenticationManager(
		AuthenticationConfiguration config) throws Exception {
		return config.getAuthenticationManager();
	}

	@Bean
	public CorsConfigurationSource corsConfigurationSource() {
		Set<String> origins = new LinkedHashSet<>();
		if (corsAllowedOrigins != null && !corsAllowedOrigins.isBlank()) {
			Arrays.stream(corsAllowedOrigins.split(","))
					.map(String::trim)
					.filter(s -> !s.isBlank())
					.forEach(origins::add);
		}
		if (frontendBaseUrl != null && !frontendBaseUrl.isBlank()) {
			origins.add(frontendBaseUrl.trim());
		}

		CorsConfiguration configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(List.copyOf(origins));
		configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		configuration.setAllowedHeaders(List.of("*"));
		configuration.setAllowCredentials(true);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", configuration);
		return source;
	}
}
