package libreriape.service;

import libreriape.entity.Empleado;
import java.util.List;

public interface EmpleadoService {

    List<Empleado> listarTodos();

    Empleado obtenerPorId(Long id);

    void guardar(Empleado empleado);

    void toggleEstado(Long id);
}