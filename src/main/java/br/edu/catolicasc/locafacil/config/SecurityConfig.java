package br.edu.catolicasc.locafacil.config;

import br.edu.catolicasc.locafacil.repository.UsuarioRepository;
import br.edu.catolicasc.locafacil.security.JwtAuthenticationFilter;
import br.edu.catolicasc.locafacil.security.JwtService;
import br.edu.catolicasc.locafacil.security.UsuarioDetailsService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationProvider authenticationProvider(UsuarioDetailsService usuarios,
                                                          PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(usuarios);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter(JwtService jwtService, UsuarioRepository usuarios) {
        return new JwtAuthenticationFilter(jwtService, usuarios);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
            AuthenticationProvider authenticationProvider, JwtAuthenticationFilter jwtFilter) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(Customizer.withDefaults())
            .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authenticationProvider(authenticationProvider)
            .exceptionHandling(errors -> errors
                .authenticationEntryPoint((request, response, exception) -> {
                    response.setStatus(401);
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"mensagem\":\"Autenticação necessária ou token inválido\"}");
                })
                .accessDeniedHandler((request, response, exception) -> {
                    response.setStatus(403);
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"mensagem\":\"Você não tem permissão para esta operação\"}");
                }))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/auth/login", "/auth/registro").permitAll()
                .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .requestMatchers("/h2-console/**").permitAll()
                .requestMatchers("/usuarios/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/locacoes/*/pagamentos").hasAnyRole("ADMIN", "ATENDENTE")
                .requestMatchers(HttpMethod.PATCH, "/locacoes/*/retirada", "/locacoes/*/devolucao")
                    .hasAnyRole("ADMIN", "ATENDENTE")
                .requestMatchers("/manutencoes/**").hasAnyRole("ADMIN", "ATENDENTE")
                .requestMatchers("/clientes/**").hasAnyRole("ADMIN", "ATENDENTE")
                .requestMatchers(HttpMethod.GET, "/veiculos/**", "/categorias/**", "/filiais/**", "/opcionais/**")
                    .hasAnyRole("ADMIN", "ATENDENTE", "CLIENTE")
                .requestMatchers("/veiculos/**", "/categorias/**", "/filiais/**", "/opcionais/**")
                    .hasAnyRole("ADMIN", "ATENDENTE")
                .requestMatchers("/locacoes/**").authenticated()
                .anyRequest().authenticated())
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
