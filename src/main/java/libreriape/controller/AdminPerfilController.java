package libreriape.controller;

import libreriape.dto.CustomUserDetails;
import libreriape.entity.Administrador;
import libreriape.service.AdministradorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.web.bind.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;


@Controller
@RequestMapping("/admin/perfil")
public class AdminPerfilController {

    @Autowired
    private AdministradorService administradorService;

    @GetMapping
    public String mostrarPerfil(@AuthenticationPrincipal CustomUserDetails user, Model model,
                                @RequestParam(required = false) String exito,
                                @RequestParam(required = false) String errorPassword) {

        Long id =  user.getId();


        Administrador admin = administradorService.obtenerAdmin(id);

        model.addAttribute("usuarioNombre",user.getNombreCompleto());
        model.addAttribute("administrador", admin);

        model.addAttribute("mensajeExito",  exito         != null ? "Cambios guardados correctamente." : null);
        model.addAttribute("errorPassword", errorPassword != null);

        return "admin/perfil";
    }


    @PostMapping("/guardar")
    public String guardarDatos(@RequestParam Long id,
                               @RequestParam String nombre,
                               @RequestParam String apellido,
                               @RequestParam String correo,
                               @RequestParam String telefono  ) {

        administradorService.actualizarDatos(id, nombre, apellido, correo, telefono);

        return "redirect:/admin/perfil?exito=true";
    }


    @PostMapping("/cambiarPassword")
    public String cambiarPassword(@RequestParam Long id,
                                  @RequestParam String passwordActual,
                                  @RequestParam String nuevaPassword,
                                  @RequestParam String confirmarPassword) {

        boolean exito = administradorService.cambiarPassword(
                id, passwordActual, nuevaPassword, confirmarPassword);

        if (!exito) {
            return "redirect:/admin/perfil?errorPassword=true";
        }

        return "redirect:/admin/perfil?exito=true";
    }
}