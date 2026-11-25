package studyplan.modelo;

/** Resultado inmutable con el total, el conteo por estado y el porcentaje de tareas completadas. */
public class ResumenTareas {

    private final int total;
    private final int pendientes;
    private final int enProceso;
    private final int completadas;
    private final double porcentajeCompletado;

    public ResumenTareas(int total, int pendientes, int enProceso, int completadas,
            double porcentajeCompletado) {
        this.total = total;
        this.pendientes = pendientes;
        this.enProceso = enProceso;
        this.completadas = completadas;
        this.porcentajeCompletado = porcentajeCompletado;
    }

    public int getTotal() {
        return total;
    }

    public int getPendientes() {
        return pendientes;
    }

    public int getEnProceso() {
        return enProceso;
    }

    public int getCompletadas() {
        return completadas;
    }

    /** Devuelve el porcentaje calculado en escala de 0 a 100 cuando el resumen proviene del servicio. */
    public double getPorcentajeCompletado() {
        return porcentajeCompletado;
    }
}
