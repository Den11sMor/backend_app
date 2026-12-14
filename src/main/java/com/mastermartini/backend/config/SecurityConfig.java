package com.mastermartini.backend.config;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
@Configuration @EnableWebSecurity
public class SecurityConfig {
 @Bean public PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
 @Bean public SecurityFilterChain securityFilterChain(HttpSecurity http, AutenticacionActual actual) throws Exception {
  http.csrf(c->c.disable()).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
   .authorizeHttpRequests(a->a
    .requestMatchers(HttpMethod.POST,"/api/usuarios/registro","/api/usuarios/login","/api/usuarios/recuperar").permitAll()
    .requestMatchers(HttpMethod.GET,"/api/intereses","/api/estado").permitAll()
    .requestMatchers("/api/usuarios/me","/api/usuarios/recuperacion-codigo").authenticated()
    .requestMatchers("/api/usuarios","/api/usuarios/*/rol").hasRole("ADMINISTRADOR")
    .requestMatchers(HttpMethod.GET,"/api/cursos/**","/api/recetas/**","/api/videos/**","/api/contenidos/**").authenticated()
    .requestMatchers("/api/cursos/**","/api/videos/**").hasAnyRole("ADMINISTRADOR","INSTRUCTOR")
    .requestMatchers("/api/recetas/**").hasAnyRole("ADMINISTRADOR","EDITOR")
    .requestMatchers("/api/contenidos/**").hasRole("ADMINISTRADOR")
    .anyRequest().authenticated())
   .oauth2ResourceServer(o->o.jwt(j->j.jwtAuthenticationConverter(actual)));
  return http.build();
 }
}
