package libreriape.config;

import jakarta.servlet.DispatcherType;
import libreriape.util.JwtTokenValidator;
import libreriape.util.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

  @Autowired
  private JwtUtils jwtUtils;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                // Falsificacion de peticion en sitios web Cruzados
                .csrf(csrf -> csrf.disable()) // desactivado por usar JWT

                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .authorizeHttpRequests(auth -> auth

                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/login","/Img/**", "/inicio", "/usuario/**", "/volver", "/css/**", "/js/**", "/error", "/favicon.ico").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/empleado/**").hasRole("EMPLEADO")
                        .anyRequest().denyAll()
                )

                .formLogin(form -> form

                        .loginPage("/login")


                        .successHandler((request, response, authentication) -> {

                            String token = jwtUtils.createToken(authentication);

                            // Envolvemos el JWT en una Cookie para el navegador
                            ResponseCookie jwtCookie = ResponseCookie.from("JWT_TOKEN", token)

                                    .httpOnly(true)                                                                                                 //  invisible para JavaScript
                                    .secure(false)                                                                                                  // Permitido para http
                                    .maxAge(7200)
                                    .path("/")
                                    .sameSite("Lax")                                                                                                // No envies la cokie si viene de una socitud externa
                                    .build();

                            response.addHeader(HttpHeaders.SET_COOKIE, jwtCookie.toString());

                            // obtenemos el rol  de ese usuario
                            var roles = authentication.getAuthorities();

                            boolean isAdmin = roles.stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

                            if (isAdmin) {
                                response.sendRedirect("/admin/empleados");
                            } else {
                                response.sendRedirect("/empleado/inventario");
                            }                                                                     })


                        .failureHandler((request, response, exception) -> {

                            // Se lanza la excepcion tras  cuenta inactiva .
                            if (exception instanceof DisabledException) {
                                response.sendRedirect("/login?inactiva=true");
                            } else {
                                response.sendRedirect("/login?error=true");
                            }                                                                        })
                        .permitAll()
                )

                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login")
                        .invalidateHttpSession(true)    // Borra cualquier rastro de la sesión del servidor.
                        .deleteCookies("JSESSIONID" , "JWT_TOKEN" )
                        .permitAll()
                )

                // ubica FiltroJWT  antes del filtro "UsernamePasswordAuthenticationFilter"
        .addFilterBefore(new JwtTokenValidator(jwtUtils), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    // ─── 2. EL AUTHENTICATION MANAGER )──────────────────────────────
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    // ─── 3. EL DAO AUTHENTICATION PROVIDER ─────────────────────────

    @Bean
    public AuthenticationProvider authenticationProvider(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {

        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();

        provider.setPasswordEncoder(passwordEncoder);
        provider.setUserDetailsService(userDetailsService);

        return provider;
    }
    // ─── 4. PASSWORD ENCODER ───────────────────────────────────────
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

  }