package libreriape.util;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.Claim;
import com.auth0.jwt.interfaces.DecodedJWT;
import libreriape.dto.CustomUserDetails;
import libreriape.entity.Usuario;
import libreriape.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.stereotype.Component;
import java.util.Date;
import java.util.UUID;
import java.util.stream.Collectors;

@Component //  para que Spring pueda inyectarlo en los filtros

public class JwtUtils {

    @Value("${security.jwt.key.private}")
    private String privateKey;

    @Value("${security.jwt.user.generator}")
    private String userGenerator;


    public String createToken(Authentication authentication) {

        Algorithm algorithm = Algorithm.HMAC256(this.privateKey);

        // Agarra mi "authentication" alojado en contextHolder xq pasare a extraer sus datos para mi JWT.
        CustomUserDetails userPrincipal = (CustomUserDetails) authentication.getPrincipal();

        String username = userPrincipal.getUsername();
        Long usuarioId = userPrincipal.getId();
        String nombreCompleto = userPrincipal.getNombreCompleto();
        String authorities = userPrincipal.getAuthorities().iterator().next().getAuthority();


        return JWT.create()
                .withIssuer(this.userGenerator)
                .withSubject(username)
                .withClaim("authorities", authorities)
                .withClaim("usuarioId", usuarioId)
                .withClaim("usuarioNombre", nombreCompleto)
                .withIssuedAt(new Date())                                                                          // fecha actual creacion
                .withExpiresAt(new Date(System.currentTimeMillis()+7200000))
                .withJWTId(UUID.randomUUID().toString())
                .withNotBefore(new Date(System.currentTimeMillis()))                                                //se crea al instante
                .sign(algorithm);
    }

    public DecodedJWT validateToken(String token) {
        try {
            Algorithm algorithm = Algorithm.HMAC256(this.privateKey);

            // Crea el verificador coonfigurado
            JWTVerifier verifier =

                    JWT.require(algorithm)
                    .withIssuer(this.userGenerator)
                    .build();

            // Ahora si validamos , si  pasa devuelve el token
            return verifier.verify(token);

        } catch (JWTVerificationException exception) {

            throw new JWTVerificationException("Token JWT inválido, alterado o expirado.");
        }
    }

    public String extractUsername(DecodedJWT decodedJWT) {
        return decodedJWT.getSubject();
    }


    public Claim getSpecificClaim(DecodedJWT decodedJWT, String claimName) {
        return decodedJWT.getClaim(claimName);
    }
}