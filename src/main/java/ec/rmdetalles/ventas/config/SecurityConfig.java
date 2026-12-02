package ec.rmdetalles.ventas.config;

import ec.rmdetalles.ventas.repository.*;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.*;
import java.util.List;

@Configuration
public class SecurityConfig {
    @Bean
    NegocioAuthorizationFilter negocioAuthorizationFilter(
            AccesoNegocioRepository a, NegocioRepository n, FrontendNegocioRepository f) {
        return new NegocioAuthorizationFilter(a, n, f);
    }

    @Bean
    FilterRegistrationBean<NegocioAuthorizationFilter> disableContainerRegistration(
            NegocioAuthorizationFilter f) {
        FilterRegistrationBean<NegocioAuthorizationFilter> b = new FilterRegistrationBean<>(f);
        b.setEnabled(false);
        return b;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, NegocioAuthorizationFilter filter)
            throws Exception {
        http.csrf(c -> c.disable())
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(
                        a ->
                                a.requestMatchers(
                                                "/v3/api-docs",
                                                "/v3/api-docs/**",
                                                "/v3/api-docs.yaml")
                                        .permitAll()
                                        .requestMatchers("/actuator/health", "/actuator/health/**")
                                        .permitAll()
                                        .requestMatchers(HttpMethod.POST,"/api/v1/ventas/*/anular").hasAuthority("VENTAS_ANULAR")
                                        .requestMatchers(HttpMethod.POST,"/api/v1/ventas/*/corregir").hasAuthority("VENTAS_CORREGIR")
                                        .requestMatchers(HttpMethod.POST,"/api/v1/ventas/cotizar").hasAnyAuthority("VENTAS_REGISTRAR","VENTAS_CORREGIR")
                                        .requestMatchers(HttpMethod.GET, "/api/v1/**")
                                        .hasAuthority("VENTAS_CONSULTAR")
                                        .requestMatchers(HttpMethod.POST, "/api/v1/**")
                                        .hasAuthority("VENTAS_REGISTRAR")
                                        .anyRequest()
                                        .denyAll())
                .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()))
                .addFilterAfter(filter, BearerTokenAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(FrontendNegocioRepository frontends) {
        return request -> {
            String origin = request.getHeader("Origin");
            if (origin == null || origin.isBlank() || !frontends.existeOrigenActivo(origin))
                return null;
            CorsConfiguration c = new CorsConfiguration();
            c.setAllowedOrigins(List.of(origin));
            c.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
            c.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Negocio-Codigo"));
            c.setExposedHeaders(List.of("Location"));
            c.setAllowCredentials(true);
            return c;
        };
    }
}
