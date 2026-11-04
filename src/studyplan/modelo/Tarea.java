package studyplan.modelo;

import java.time.LocalDate;

public class Tarea {

    // El identificador se recibe y se conserva durante toda la vida de la tarea.
    private final String id;
    private String materiaId;
    private String titulo;
    private String descripcion;
    private LocalDate fechaEntrega;
    private Prioridad prioridad;
    private EstadoTarea estado;

    public Tarea(String id, String materiaId, String titulo, String descripcion,
            LocalDate fechaEntrega, Prioridad prioridad, EstadoTarea estado) {
        this.id = id;
        this.materiaId = materiaId;
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.fechaEntrega = fechaEntrega;
        this.prioridad = prioridad;
        this.estado = estado;
    }

    public String getId() {
        return id;
    }

    public String getMateriaId() {
        return materiaId;
    }

    public void setMateriaId(String materiaId) {
        this.materiaId = materiaId;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public LocalDate getFechaEntrega() {
        return fechaEntrega;
    }

    public void setFechaEntrega(LocalDate fechaEntrega) {
        this.fechaEntrega = fechaEntrega;
    }

    public Prioridad getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(Prioridad prioridad) {
        this.prioridad = prioridad;
    }

    public EstadoTarea getEstado() {
        return estado;
    }

    public void setEstado(EstadoTarea estado) {
        this.estado = estado;
    }
}
