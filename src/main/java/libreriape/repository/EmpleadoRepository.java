package libreriape.repository;

import libreriape.entity.Empleado;
import org.springframework.data.jpa.repository.JpaRepository;

public interface  EmpleadoRepository extends JpaRepository<Empleado, Long> {



}