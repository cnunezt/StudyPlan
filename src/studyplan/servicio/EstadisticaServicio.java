package studyplan.servicio;

import java.io.IOException;
import java.util.List;
import studyplan.modelo.ResumenTareas;
import studyplan.modelo.Tarea;

public class EstadisticaServicio {

    private final TareaServicio tareaServicio;

    public EstadisticaServicio() {
        this(new TareaServicio());
    }

    public EstadisticaServicio(TareaServicio tareaServicio) {
        if (tareaServicio == null) {
            throw new IllegalArgumentException("El servicio de tareas no puede ser null.");
        }
        this.tareaServicio = tareaServicio;
    }

    public ResumenTareas calcularResumen() throws IOException {
        List<Tarea> tareas = tareaServicio.listar();
        int pendientes = 0;
        int enProceso = 0;
        int completadas = 0;
        for (Tarea tarea : tareas) {
            switch (tarea.getEstado()) {
                case PENDIENTE:
                    pendientes++;
                    break;
                case EN_PROCESO:
                    enProceso++;
                    break;
                case COMPLETADA:
                    completadas++;
                    break;
            }
        }
        int total = tareas.size();
        double porcentajeCompletado = total == 0 ? 0.0 : 100.0 * completadas / total;
        return new ResumenTareas(total, pendientes, enProceso, completadas, porcentajeCompletado);
    }
}
