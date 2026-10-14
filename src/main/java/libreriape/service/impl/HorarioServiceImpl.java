package libreriape.service.impl;

import libreriape.entity.HorarioUnDIa;
import libreriape.entity.Empleado;
import libreriape.repository.HorarioRepository;
import libreriape.service.HorarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class HorarioServiceImpl implements HorarioService {

    @Autowired
    private HorarioRepository horarioRepository;


    @Override
    public List<HorarioUnDIa> listarTodos() {
        return horarioRepository.findAll();
    }


    @Override
    public void guardar(HorarioUnDIa horarioUnDIa) {
        horarioRepository.save(horarioUnDIa);
    }

    @Override

    @Transactional
    public void eliminarPorEmpleado(Empleado empleado) {
        // elimina horarios asignados  a ese empleado
        horarioRepository.deleteByEmpleado(empleado);
    }

}