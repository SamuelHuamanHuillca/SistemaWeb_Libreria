package libreriape.util;

import com.auth0.jwt.interfaces.DecodedJWT;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import libreriape.dto.CustomUserDetails;
import libreriape.util.JwtUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.Collection;
import java.util.List;

public class JwtTokenValidator extends OncePerRequestFilter {

    private final JwtUtils jwtUtils;

    public JwtTokenValidator(JwtUtils jwtUtils) {
        this.jwtUtils = jwtUtils;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {

        String jwtToken = null;

        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if ("JWT_TOKEN".equals(cookie.getName())) {
                    jwtToken = cookie.getValue();
                    break;
                }
            }
        }

        //

        if (jwtToken != null) {
            try {

                DecodedJWT decodedJWT = jwtUtils.validateToken(jwtToken);

                //  extrae los claims del token
                String username = jwtUtils.extractUsername(decodedJWT);
                String stringAuthorities = jwtUtils.getSpecificClaim(decodedJWT, "authorities").asString();
                Long usuarioId = jwtUtils.getSpecificClaim(decodedJWT, "usuarioId").asLong();
                String nombreCompleto = jwtUtils.getSpecificClaim(decodedJWT, "usuarioNombre").asString();
                List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority(stringAuthorities));

                CustomUserDetails customUser = new CustomUserDetails(usuarioId, nombreCompleto, username, authorities);

               // Crea segurityContextHolder  limpia completamente vacía
                SecurityContext context = SecurityContextHolder.createEmptyContext();

                Authentication authenticationToken = new UsernamePasswordAuthenticationToken(customUser, null, authorities);

                // metemos el carnet de identidad dentro de la caja
                context.setAuthentication(authenticationToken);

                SecurityContextHolder.setContext(context);

            } catch (Exception e) {

                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);                  //pasa
    }
}