package libreriape.service;

import libreriape.entity.Administrador;

public interface AdministradorService {

    Administrador obtenerAdmin(Long id);

    void actualizarDatos(Long id, String nombre, String apellido, String correo, String telefono);

    boolean cambiarPassword(Long id, String passwordActual, String nuevaPassword, String confirmarPassword);
}