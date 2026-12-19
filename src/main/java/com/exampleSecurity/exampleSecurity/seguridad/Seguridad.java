package com.exampleSecurity.exampleSecurity.seguridad;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;

import static jakarta.servlet.DispatcherType.ERROR;
import static jakarta.servlet.DispatcherType.FORWARD;
import static org.springframework.http.HttpMethod.*;
import static org.springframework.security.crypto.password.Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256;
import static org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER;
import static org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher.pathPattern;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
class Seguridad {
    @Bean
    @Profile("mysql")
    PasswordEncoder codificador() {
        return new Pbkdf2PasswordEncoder("", 16, 600_000, PBKDF2WithHmacSHA256);
    }

    @Bean
    @Profile("mysql")
    UserDetailsService gestor(Environment entorno, PasswordEncoder codificador) {
        String usuario = entorno.getRequiredProperty("NEBULA_USER");
        String clave = entorno.getRequiredProperty("NEBULA_PASSWORD");
        if (usuario.isBlank() || !usuario.equals(usuario.strip()) || clave.isBlank() || clave.length() < 14) {
            throw new IllegalStateException("Define NEBULA_USER sin espacios exteriores y NEBULA_PASSWORD de 14 caracteres como mínimo.");
        }
        var cuenta = User.withUsername(usuario).password(codificador.encode(clave)).roles("ADMIN").build();
        return new InMemoryUserDetailsManager(cuenta);
    }

    @Bean
    @Profile("!mysql")
    UserDetailsService sinCuentas() {
        return new InMemoryUserDetailsManager();
    }

    @Bean
    SecurityFilterChain reglas(HttpSecurity http, Environment entorno,
                               @Value("${server.servlet.session.cookie.name:JSESSIONID}") String cookie) throws Exception {
        boolean demo = !entorno.matchesProfiles("mysql");
        var tokens = new HttpSessionCsrfTokenRepository();
        http.csrf(c -> c.csrfTokenRepository(tokens))
                .requestCache(c -> c.disable())
                .headers(h -> h.referrerPolicy(r -> r.policy(NO_REFERRER))
                        .contentSecurityPolicy(c -> c.policyDirectives(
                                "default-src 'none'; script-src 'self'; style-src 'self'; img-src 'self'; "
                                + "connect-src 'self'; font-src 'self'; object-src 'none'; base-uri 'none'; "
                                + "form-action 'self'; frame-ancestors 'none'")))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> error(res, 401, "Inicia sesión para continuar."))
                        .accessDeniedHandler((req, res, ex) -> error(res, 403, "Acceso denegado.")))
                .authorizeHttpRequests(a -> {
                    a.dispatcherTypeMatchers(ERROR, FORWARD).permitAll()
                            .requestMatchers(GET, "/", "/index.html", "/nebula.css", "/nebula.js", "/datos.js",
                                    "/arte/*.svg", "/arte/*.jpg", "/arte/*.webp", "/api/sesion").permitAll()
                            .requestMatchers(GET, "/users", "/users/{id}/view", "/usuariopaginada", "/proyectos",
                                    "/proyectos/{id}/view", "/direccions", "/direccions/{id}/view",
                                    "/roll", "/roll/{id}/view", "/login").permitAll();
                    if (demo) a.requestMatchers(GET, "/api/equipo").permitAll();
                    else a.requestMatchers(GET, "/api/equipo").authenticated();
                    a.requestMatchers(POST, "/api/demo", "/api/login").denyAll()
                            .requestMatchers(GET, "/api/usuarios/{id}").hasRole("ADMIN")
                            .requestMatchers(POST, "/api/**").hasRole("ADMIN")
                            .requestMatchers(PUT, "/api/**").hasRole("ADMIN")
                            .requestMatchers(PATCH, "/api/**").hasRole("ADMIN")
                            .requestMatchers(DELETE, "/api/**").hasRole("ADMIN")
                            .anyRequest().denyAll();
                })
                .logout(l -> l.logoutUrl("/api/logout").deleteCookies(cookie)
                        .logoutSuccessHandler((req, res, auth) -> res.setStatus(204)));

        if (demo) {
            http.addFilterAt(accesoDemo(tokens), UsernamePasswordAuthenticationFilter.class);
        } else {
            http.formLogin(l -> l.loginPage("/login").loginProcessingUrl("/api/login")
                    .successHandler((req, res, auth) -> res.setStatus(204))
                    .failureHandler((req, res, ex) -> error(res, 401, "Usuario o contraseña incorrectos.")));
        }
        return http.build();
    }

    // El acceso de muestra solo se instala en la demo y nunca utiliza fichas ni roles del equipo.
    private UsernamePasswordAuthenticationFilter accesoDemo(HttpSessionCsrfTokenRepository tokens) {
        var acceso = new UsernamePasswordAuthenticationFilter(solicitud ->
                UsernamePasswordAuthenticationToken.authenticated("gestor", null, AuthorityUtils.createAuthorityList("ROLE_ADMIN")));
        acceso.setRequiresAuthenticationRequestMatcher(pathPattern(POST, "/api/demo"));
        acceso.setSecurityContextRepository(new HttpSessionSecurityContextRepository());
        acceso.setSessionAuthenticationStrategy(new CompositeSessionAuthenticationStrategy(List.of(
                new ChangeSessionIdAuthenticationStrategy(), new CsrfAuthenticationStrategy(tokens))));
        acceso.setAuthenticationSuccessHandler((req, res, auth) -> res.setStatus(204));
        return acceso;
    }

    private static void error(HttpServletResponse respuesta, int estado, String mensaje) throws IOException {
        respuesta.setStatus(estado);
        respuesta.setContentType("application/json;charset=UTF-8");
        respuesta.getWriter().write("{\"error\":\"" + mensaje + "\"}");
    }
}
