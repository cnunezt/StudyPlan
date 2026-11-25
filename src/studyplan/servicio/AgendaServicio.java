package studyplan.servicio;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import studyplan.modelo.Configuracion;
import studyplan.modelo.EstadoTarea;
import studyplan.modelo.Examen;
import studyplan.modelo.Tarea;

public class AgendaServicio {

    private final TareaServicio tareaServicio;
    private final ExamenServicio examenServicio;

    public AgendaServicio() {
        this(new TareaServicio(), new ExamenServicio());
    }

    public AgendaServicio(TareaServicio tareaServicio, ExamenServicio examenServicio) {
        if (tareaServicio == null) {
            throw new IllegalArgumentException("El servicio de tareas no puede ser null.");
        }
        if (examenServicio == null) {
            throw new IllegalArgumentException("El servicio de exámenes no puede ser null.");
        }
        this.tareaServicio = tareaServicio;
        this.examenServicio = examenServicio;
    }

    public List<Tarea> tareasDelDia(LocalDate fecha) throws IOException {
        validarFecha(fecha);
        List<Tarea> tareas = new ArrayList<>();
        for (Tarea tarea : tareaServicio.listar()) {
            if (fecha.equals(tarea.getFechaEntrega())) {
                tareas.add(tarea);
            }
        }
        return tareas;
    }

    public List<Examen> examenesDelDia(LocalDate fecha) throws IOException {
        validarFecha(fecha);
        List<Examen> examenes = new ArrayList<>();
        for (Examen examen : examenServicio.listar()) {
            if (fecha.equals(examen.getFecha())) {
                examenes.add(examen);
            }
        }
        examenes.sort(Comparator.comparing(Examen::getHoraInicio));
        return examenes;
    }

    public ConsultaMes consultarMes(LocalDate fechaSeleccionada) throws IOException {
        validarFecha(fechaSeleccionada);
        YearMonth mes = YearMonth.from(fechaSeleccionada);
        Set<LocalDate> diasConPendientes = new HashSet<>();
        List<Tarea> tareasDelDia = new ArrayList<>();
        List<Examen> examenesDelDia = new ArrayList<>();

        for (Tarea tarea : tareaServicio.listar()) {
            LocalDate fecha = tarea.getFechaEntrega();
            if (fechaSeleccionada.equals(fecha)) {
                tareasDelDia.add(tarea);
            }
            if (estaActiva(tarea) && mes.equals(YearMonth.from(fecha))) {
                diasConPendientes.add(fecha);
            }
        }
        for (Examen examen : examenServicio.listar()) {
            LocalDate fecha = examen.getFecha();
            if (fechaSeleccionada.equals(fecha)) {
                examenesDelDia.add(examen);
            }
            if (!examen.isRealizado() && mes.equals(YearMonth.from(fecha))) {
                diasConPendientes.add(fecha);
            }
        }
        examenesDelDia.sort(Comparator.comparing(Examen::getHoraInicio));
        return new ConsultaMes(diasConPendientes, tareasDelDia, examenesDelDia);
    }

    public List<Tarea> tareasVencidas(LocalDate hoy) throws IOException {
        validarFecha(hoy);
        List<Tarea> tareas = new ArrayList<>();
        for (Tarea tarea : tareaServicio.listar()) {
            if (estaActiva(tarea) && tarea.getFechaEntrega().isBefore(hoy)) {
                tareas.add(tarea);
            }
        }
        tareas.sort(Comparator.comparing(Tarea::getFechaEntrega));
        return tareas;
    }

    public List<Tarea> tareasProximas(LocalDate hoy) throws IOException {
        return tareasProximas(hoy, Configuracion.DIAS_PREDETERMINADOS);
    }

    public List<Tarea> tareasProximas(LocalDate hoy, int diasRecordatorios) throws IOException {
        LocalDate hasta = ultimoDiaPeriodo(hoy, diasRecordatorios);
        List<Tarea> tareas = new ArrayList<>();
        for (Tarea tarea : tareaServicio.listar()) {
            LocalDate entrega = tarea.getFechaEntrega();
            if (estaActiva(tarea) && !entrega.isBefore(hoy) && !entrega.isAfter(hasta)) {
                tareas.add(tarea);
            }
        }
        tareas.sort(Comparator.comparing(Tarea::getFechaEntrega));
        return tareas;
    }

    public List<Examen> examenesProximos(LocalDateTime ahora) throws IOException {
        return examenesProximos(ahora, Configuracion.DIAS_PREDETERMINADOS);
    }

    public List<Examen> examenesProximos(LocalDateTime ahora, int diasRecordatorios) throws IOException {
        if (ahora == null) {
            throw new IllegalArgumentException("La fecha y hora de consulta son obligatorias.");
        }
        LocalDateTime hasta = ultimoDiaPeriodo(ahora.toLocalDate(), diasRecordatorios).atTime(LocalTime.MAX);
        List<Examen> examenes = new ArrayList<>();
        for (Examen examen : examenServicio.listar()) {
            LocalDateTime inicio = examen.getFecha().atTime(examen.getHoraInicio());
            if (!examen.isRealizado() && !inicio.isBefore(ahora) && !inicio.isAfter(hasta)) {
                examenes.add(examen);
            }
        }
        examenes.sort(Comparator.comparing(Examen::getFecha).thenComparing(Examen::getHoraInicio));
        return examenes;
    }

    public LocalDate ultimoDiaPeriodo(LocalDate hoy, int diasRecordatorios) {
        validarFecha(hoy);
        if (diasRecordatorios < Configuracion.DIAS_MINIMOS || diasRecordatorios > Configuracion.DIAS_MAXIMOS) {
            throw new IllegalArgumentException("diasRecordatorios debe estar entre 1 y 30.");
        }
        return hoy.plusDays(diasRecordatorios - 1);
    }

    private boolean estaActiva(Tarea tarea) {
        return tarea.getEstado() == EstadoTarea.PENDIENTE
                || tarea.getEstado() == EstadoTarea.EN_PROCESO;
    }

    private void validarFecha(LocalDate fecha) {
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha de consulta es obligatoria.");
        }
    }

    public static final class ConsultaMes {

        private final Set<LocalDate> diasConPendientes;
        private final List<Tarea> tareasDelDia;
        private final List<Examen> examenesDelDia;

        private ConsultaMes(Set<LocalDate> diasConPendientes, List<Tarea> tareasDelDia,
                List<Examen> examenesDelDia) {
            this.diasConPendientes = diasConPendientes;
            this.tareasDelDia = tareasDelDia;
            this.examenesDelDia = examenesDelDia;
        }

        public Set<LocalDate> getDiasConPendientes() {
            return diasConPendientes;
        }

        public List<Tarea> getTareasDelDia() {
            return tareasDelDia;
        }

        public List<Examen> getExamenesDelDia() {
            return examenesDelDia;
        }
    }
}
