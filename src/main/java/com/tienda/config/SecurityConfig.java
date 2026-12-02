package com.tienda.config;

import com.tienda.repository.UsuarioRepository;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;

import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.RegexRequestMatcher;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Autenticacion de usuarios y roles desde MySQL.
    @Bean
    public UserDetailsService users(UsuarioRepository usuarioRepository) {

        return username -> {

            var usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() ->
                    new UsernameNotFoundException("Usuario no encontrado."));

            String[] roles = usuario.getRoles().stream()
                .map(rol -> "USER".equals(rol.getRol())
                    ? "USUARIO" : rol.getRol())
                .distinct()
                .toArray(String[]::new);

            return User.withUsername(usuario.getUsername())
                .password(usuario.getPassword())
                .disabled(!usuario.isActivo())
                .roles(roles)
                .build();
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(auth -> auth
                    // El catálogo es público y permite filtrar categorías.
                    .requestMatchers(HttpMethod.GET, "/",
                            "/login", "/acceso_denegado", "/error",
                            "/css/**", "/js/**", "/img/**", "/fav/**",
                            "/webjars/**", "/uploads/**").permitAll()
                    // Solo el filtro por ID numérico es público; /consultas/listado NO lo es.
                    .requestMatchers(new RegexRequestMatcher("^/consultas/[0-9]+$", "GET")).permitAll()
                    // Operaciones que modifican datos: solo ADMIN, también en servidor.
                    .requestMatchers(HttpMethod.POST, "/categoria/**", "/producto/**").hasRole("ADMIN")
                    .requestMatchers(HttpMethod.GET, "/categoria/nuevo", "/producto/nuevo",
                            "/categoria/modificar/**", "/producto/modificar/**").hasRole("ADMIN")
                    // Lectura de inventario y reportes de consulta.
                    .requestMatchers("/carrito", "/carrito/**").hasAnyRole("ADMIN", "USUARIO")
                    .requestMatchers("/categoria/listado", "/producto/listado", "/consultas/**")
                            .hasAnyRole("ADMIN", "VENDEDOR")
                    .requestMatchers("/constante/**").hasRole("ADMIN")
                    .requestMatchers("/usuario_rol/**").hasRole("ADMIN")
                    .anyRequest().authenticated()
                )
                .formLogin(login -> login
                    .loginPage("/login")
                    .defaultSuccessUrl("/", true)
                    .permitAll())
                .logout(logout -> logout
                    .logoutUrl("/logout")
                    .logoutSuccessUrl("/?logout")
                    .permitAll())
                .exceptionHandling(errors -> errors.accessDeniedPage("/acceso_denegado"))
                .build();
    }
}
