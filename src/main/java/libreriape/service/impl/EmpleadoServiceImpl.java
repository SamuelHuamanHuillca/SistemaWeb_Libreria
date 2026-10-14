package libreriape.service.impl;

import libreriape.entity.Empleado;
import libreriape.repository.EmpleadoRepository;
import libreriape.service.EmpleadoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EmpleadoServiceImpl implements EmpleadoService {

    @Autowired
    private EmpleadoRepository empleadoRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public List<Empleado> listarTodos() {
        return empleadoRepository.findAll();
    }

    @Override
    public Empleado obtenerPorId(Long id) {
        return  empleadoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Empleado no encontrado"));
    }

    @Override
    public void guardar(Empleado empleado) {

        if (empleado.getId() == null) {
            // NUEVO
            empleado.setActivo(true);
            empleado.setRol("EMPLEADO");

            //inyecta contra encriptada
            String passwordEncriptada = passwordEncoder.encode(empleado.getPassword());
           empleado.setPassword(passwordEncriptada);

        } else {

            // EDITAR
            Empleado actual = empleadoRepository.findById(empleado.getId())
                    .orElseThrow(() -> new RuntimeException("Empleado no encontrado"));

             //Si no editaron contraseña , conservamos la de la BD
            if (empleado.getPassword() == null || empleado.getPassword().isBlank()) {
                empleado.setPassword(actual.getPassword());
            } else {

                // Si editaron contraseña  , la inyectamos encriptada
                 String nuevoPasswordEncriptada= passwordEncoder.encode(empleado.getPassword());
                 empleado.setPassword(nuevoPasswordEncriptada);

            }

            empleado.setRol("EMPLEADO");
        }
        empleadoRepository.save(empleado);
    }


    @Override
    public void toggleEstado(Long id) {
        Empleado empleado = obtenerPorId(id);
        empleado.setActivo(!empleado.isActivo());
        empleadoRepository.save(empleado);
    }
}