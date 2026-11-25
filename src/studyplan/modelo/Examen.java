package studyplan.modelo;

import java.time.LocalDate;
import java.time.LocalTime;

public class Examen {

    // El identificador se recibe y se conserva durante toda la vida del examen.
    private final String id;
    private String materiaId;
    private String titulo;
    private LocalDate fecha;
    private LocalTime horaInicio;
    private LocalTime horaFin;
    private String temas;
    private boolean realizado;

    // Un examen de un archivo anterior puede carecer de hora de finalización.
    public Examen(String id, String materiaId, String titulo, LocalDate fecha,
            LocalTime horaInicio, String temas, boolean realizado) {
        this.id = id;
        this.materiaId = materiaId;
        this.titulo = titulo;
        this.fecha = fecha;
        this.horaInicio = horaInicio;
        this.temas = temas;
        this.realizado = realizado;
    }

    public Examen(String id, String materiaId, String titulo, LocalDate fecha,
            LocalTime horaInicio, LocalTime horaFin, String temas, boolean realizado) {
        this(id, materiaId, titulo, fecha, horaInicio, temas, realizado);
        this.horaFin = validarHoraFin(horaFin);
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
        return getHoraInicio();
    }

    public void setHora(LocalTime hora) {
        setHoraInicio(hora);
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public void setHoraInicio(LocalTime horaInicio) {
        this.horaInicio = horaInicio;
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }

    public void setHoraFin(LocalTime horaFin) {
        this.horaFin = validarHoraFin(horaFin);
    }

    private static LocalTime validarHoraFin(LocalTime horaFin) {
        if (horaFin == null) {
            throw new IllegalArgumentException("La hora de finalización es obligatoria.");
        }
        return horaFin;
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
