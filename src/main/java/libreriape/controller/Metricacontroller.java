package libreriape.controller;

import libreriape.entity.Movimiento;
import libreriape.repository.MovimientoRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.time.temporal.WeekFields;

@Controller
@RequestMapping("/admin")
public class Metricacontroller {



    private final MovimientoRepository movimientoRepository;

    public Metricacontroller(MovimientoRepository movimientoRepository) {
        this.movimientoRepository = movimientoRepository;
    }


    @GetMapping("/metricas")
    public String verMetricas(Model model) {

        List<Movimiento> movimientos = movimientoRepository.findMovimientosAnioActual();

        // Obten la fechas actuales de hoy
        LocalDate hoy = LocalDate.now();



        // G1 y G2:
        int[] entradasMes = new int[12];
        int[] salidasMes = new int[12];

        // G3 y G4:, Clave:NombreEmpleado,Valor:  (Arreglo de 6 posiciones )
        Map<String, int[]> entradasSemanaEmpleado = new HashMap<>();
        Map<String, int[]> salidasSemanaEmpleado = new HashMap<>();

        // G5:
        int[] entradasDiasSemana = new int[7];
        int[] salidasDiasSemana = new int[7];



      // Recorremos mi entidad movimientos (Extraccion fecha)
        for (Movimiento m : movimientos) {

            if (m.getFecha() == null) continue;

            LocalDate fechaM = m.getFecha().toLocalDate();
            int mAnio = fechaM.getYear();
            int mMes = fechaM.getMonthValue();
            String empNombre = m.getUsuario() != null ? m.getUsuario().getNombre() : "Desconocido";



            // ---- LÓGICA G1 Y G2:  ----
            int mesIdx = mMes - 1;
            if ("ENTRADA".equalsIgnoreCase(m.getTipo())) {
                entradasMes[mesIdx] += m.getCantidad();
            } else if ("SALIDA".equalsIgnoreCase(m.getTipo())) {
                salidasMes[mesIdx] += m.getCantidad();
            }


            // ---- LÓGICA G3 Y G4 ÚLTIMAS 6 SEMANAS  ----

            WeekFields weekFields = WeekFields.ISO;                                             // Define , Semanas (Lunes a Domingo )

            //del dia de hoy q me encuentro
            int semanaHoy = hoy.get(weekFields.weekOfWeekBasedYear());                          // N° de la semana
            int anioHoy = hoy.get(weekFields.weekBasedYear());                                  // Año de esa semana

            // de mi Objeto movimiento
            int semanaMovimiento = fechaM.get(weekFields.weekOfWeekBasedYear());
            int anioMovimiento = fechaM.get(weekFields.weekBasedYear());


           //  entre el movimiento y la fecha actual
            int semanasDiferencia = (anioHoy - anioMovimiento) * 52
                    + (semanaHoy - semanaMovimiento);


            if (semanasDiferencia >= 0 && semanasDiferencia < 6) {

                int semIdx = 5 - semanasDiferencia;

                if ("ENTRADA".equalsIgnoreCase(m.getTipo())) {

                    entradasSemanaEmpleado.putIfAbsent(empNombre, new int[6]);
                    // [0,0,0,0,0,0] , suma  en la semana correspondiente
                    entradasSemanaEmpleado.get(empNombre)[semIdx]++;

                } else if ("SALIDA".equalsIgnoreCase(m.getTipo())) {

                    salidasSemanaEmpleado.putIfAbsent(empNombre, new int[6]);

                    salidasSemanaEmpleado.get(empNombre)[semIdx]++;
                }
            }


            // ---- LÓGICA G5:----

            // diferencia dias entre fechas (obj movimiento y fecha hoy)
            long diasDiferencia = ChronoUnit.DAYS.between(fechaM, hoy);

            if (diasDiferencia >= 0 && diasDiferencia < 7) {

                int diaIdx = 6 - (int) diasDiferencia;

                if ("ENTRADA".equalsIgnoreCase(m.getTipo())) {
                    entradasDiasSemana[diaIdx] += m.getCantidad();
                } else if ("SALIDA".equalsIgnoreCase(m.getTipo())) {
                    salidasDiasSemana[diaIdx] += m.getCantidad();
                }
            }

        }


        model.addAttribute("g1Data", entradasMes);
        model.addAttribute("g2Data", salidasMes);
        model.addAttribute("g3Data", entradasSemanaEmpleado);
        model.addAttribute("g4Data", salidasSemanaEmpleado);
        model.addAttribute("g5Entradas", entradasDiasSemana);
        model.addAttribute("g5Salidas", salidasDiasSemana);

        return "admin/metricas";
    }
}