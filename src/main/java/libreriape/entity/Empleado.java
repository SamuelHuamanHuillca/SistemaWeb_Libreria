package libreriape.entity;

import jakarta.persistence.*;

@Entity
@DiscriminatorValue("EMPLEADO")
public class Empleado extends Usuario {



    public Empleado() {
        this.setRol("EMPLEADO");
    }
}