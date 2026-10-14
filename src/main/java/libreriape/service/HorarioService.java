package libreriape.service;

import libreriape.entity.HorarioUnDIa;
import libreriape.entity.Empleado;

import java.util.List;

public interface HorarioService {

    List<HorarioUnDIa> listarTodos();


    void guardar(HorarioUnDIa horarioUnDIa);

    // Elimina  horarios asignados  a ese empleado .
    void eliminarPorEmpleado(Empleado empleado);

}