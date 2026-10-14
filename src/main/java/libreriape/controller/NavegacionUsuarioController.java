package libreriape.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class NavegacionUsuarioController {


    @GetMapping("/inicio")
    public String mainPage() {

        return "main";
    }


    @GetMapping("/usuario/accion")
    public String accion() {

        return "usuario/Accion";
    }

    @GetMapping("/usuario/contacto")
    public String contacto() {

        return "usuario/contacto";
    }

    @GetMapping("/usuario/fantasia")
    public String fantasia() {

        return "usuario/Fantasia";
    }

    @GetMapping("/usuario/publicidad")
    public String publicidad() {

        return "usuario/Publicidad";
    }

    @GetMapping("/usuario/romantico")
    public String romantico() {

        return "usuario/Romantico";
    }

    @GetMapping("/usuario/terror")
    public String terror() {

        return "usuario/Terror";
    }



}
