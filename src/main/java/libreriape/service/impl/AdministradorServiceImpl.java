package libreriape.service.impl;

import libreriape.entity.Administrador;
import libreriape.repository.AdministradorRepository;
import libreriape.service.AdministradorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AdministradorServiceImpl implements AdministradorService {

    @Autowired
    private AdministradorRepository administradorRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;


    @Override
    public Administrador obtenerAdmin(Long id) {
        return
                administradorRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Administrador no encontrado"));
    }

    // ─── Editar datos personales ───────────────────────────────────
    @Override
    public void actualizarDatos(Long id, String nombre, String apellido,
                                String correo, String telefono) {

        Administrador admin = obtenerAdmin(id);
        admin.setNombre(nombre);
        admin.setApellido(apellido);
        admin.setCorreo(correo);
        admin.setTelefono(telefono);
        administradorRepository.save(admin);
    }

    @Override
    public boolean cambiarPassword(Long id, String passwordActual,
                                   String nuevaPassword, String confirmarPassword) {

        Administrador admin = obtenerAdmin(id);

        // Validar que passwordActual coincide
        if (!passwordEncoder.matches(passwordActual, admin.getPassword())) {
            return false;
        }

        // Validar que nuevaPassword y confirmarPassword coinciden
        if (!nuevaPassword.equals(confirmarPassword)) {
            return false;
        }

        String nuevaPasswordEncriptada = passwordEncoder.encode(nuevaPassword); //Encriptamos la nueva contraseña

        admin.setPassword(nuevaPasswordEncriptada);
        administradorRepository.save(admin);
        return true;
    }
}