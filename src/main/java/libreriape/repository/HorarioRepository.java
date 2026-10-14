package libreriape.repository;

import libreriape.entity.HorarioUnDIa;
import libreriape.entity.Empleado;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HorarioRepository extends JpaRepository <HorarioUnDIa, Long> {


    void  deleteByEmpleado(Empleado empleado);


}
