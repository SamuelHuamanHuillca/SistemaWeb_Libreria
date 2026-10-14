package libreriape.dto;

import libreriape.entity.Usuario;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class CustomUserDetails implements UserDetails {


    private final Long id;
    private final String nombreCompleto;


    private final String username;
    private final String password;
    private final boolean activo;
    private final Collection<? extends GrantedAuthority> authorities;


    public CustomUserDetails(Usuario usuario) {
        this.id = usuario.getId();
        this.nombreCompleto = usuario.getNombre() + " " + usuario.getApellido();
        this.username = usuario.getUsername();
        this.password = usuario.getPassword();
        this.activo = usuario.isActivo();

        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol()));

    }

    public CustomUserDetails(Long id, String nombreCompleto, String username, Collection<? extends GrantedAuthority> authorities) {
        this.id = id;
        this.nombreCompleto = nombreCompleto;
        this.username = username;
        this.password = null;
        this.activo = true;
        this.authorities = authorities;
    }



    public Long getId() { return id; }
    public String getNombreCompleto() { return nombreCompleto; }


    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() { return authorities; }

    @Override
    public String getPassword() { return password; }

    @Override
    public String getUsername() { return username; }

    @Override
    public boolean isEnabled() { return activo; }    //  El "fetiche booleano": si es false, el DAO lo valida
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
}