package libreriape.controller;

import libreriape.dto.CustomUserDetails;
import libreriape.entity.Movimiento;
import libreriape.service.MovimientoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.web.bind.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequestMapping("/empleado/mis-movimientos")
public class EmpleadoMovimientoController {

    @Autowired
    private MovimientoService movimientoService;


    @GetMapping
    public String mostrarMisMovimientos(@AuthenticationPrincipal CustomUserDetails user, Model model) {

        Long empleadoId = user.getId();

        List<Movimiento> lista = movimientoService.listarPorEmpleado(empleadoId);

        int totalEntradas = (int) lista.stream()
                .filter(m -> "ENTRADA".equals(m.getTipo()))
                .count();
        int totalSalidas = (int) lista.stream()
                .filter(m -> "SALIDA".equals(m.getTipo()))
                .count();

        model.addAttribute("misMovimientos",   lista);
        model.addAttribute("totalMovimientos", lista.size());
        model.addAttribute("totalEntradas",    totalEntradas);
        model.addAttribute("totalSalidas",     totalSalidas);

        return "empleado/mis-movimientos";
    }
}