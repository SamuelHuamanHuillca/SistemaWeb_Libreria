package libreriape.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class LoginController {


    @GetMapping("/login")
    public String mostrarLogin(@RequestParam(required = false) String error,
                               @RequestParam(required = false) String inactiva,
                               Model model) {

        model.addAttribute("errorLogin", error != null);
        model.addAttribute("cuentaInactiva", inactiva != null);
        return "login";
    }

    //volver al inicio GAAA
    @GetMapping("/volver")
    public String inicio() {
        return "main";

    }
}
