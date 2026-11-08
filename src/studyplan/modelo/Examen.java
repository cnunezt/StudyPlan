package studyplan.modelo;

import java.time.LocalDate;
import java.time.LocalTime;

public class Examen {

    // El identificador se recibe y se conserva durante toda la vida del examen.
    private final String id;
    private String materiaId;
    private String titulo;
    private LocalDate fecha;
    private LocalTime hora;
    private String temas;
    private boolean realizado;

    public Examen(String id, String materiaId, String titulo, LocalDate fecha,
            LocalTime hora, String temas, boolean realizado) {
        this.id = id;
        this.materiaId = materiaId;
        this.titulo = titulo;
        this.fecha = fecha;
        this.hora = hora;
        this.temas = temas;
        this.realizado = realizado;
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

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public LocalTime getHora() {
        return hora;
    }

    public void setHora(LocalTime hora) {
        this.hora = hora;
    }

    public String getTemas() {
        return temas;
    }

    public void setTemas(String temas) {
        this.temas = temas;
    }

    public boolean isRealizado() {
        return realizado;
    }

    public void setRealizado(boolean realizado) {
        this.realizado = realizado;
    }
}
