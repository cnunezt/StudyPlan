package studyplan.modelo;

import java.time.LocalDate;
import java.time.LocalTime;

/** Evaluación vinculada por ID a una materia. Conserva un ID propio aunque cambie su horario. */
public class Examen {

    private final String id;
    private String materiaId;
    private String titulo;
    private LocalDate fecha;
    private LocalTime horaInicio;
    private LocalTime horaFin;
    private String temas;
    private boolean realizado;

    /**
     * Representa un examen sin hora de finalización, como los del formato CSV anterior.
     *
     * @param id identificador estable del examen
     * @param materiaId identificador de la materia asociada
     * @param titulo título visible
     * @param fecha día del examen
     * @param horaInicio hora de inicio
     * @param temas contenido de la evaluación
     * @param realizado indica si el examen ya se realizó
     */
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

    /**
     * Representa un examen con hora final. El servicio valida el orden de las horas al guardarlo.
     *
     * @param id identificador estable del examen
     * @param materiaId identificador de la materia asociada
     * @param titulo título visible
     * @param fecha día del examen
     * @param horaInicio hora de inicio
     * @param horaFin hora de finalización
     * @param temas contenido de la evaluación
     * @param realizado indica si el examen ya se realizó
     * @throws IllegalArgumentException si la hora final es nula
     */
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

    /** Devuelve la hora de inicio mediante el nombre usado por el modelo anterior. */
    public LocalTime getHora() {
        return getHoraInicio();
    }

    /** Actualiza la hora de inicio mediante el nombre usado por el modelo anterior. */
    public void setHora(LocalTime hora) {
        setHoraInicio(hora);
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public void setHoraInicio(LocalTime horaInicio) {
        this.horaInicio = horaInicio;
    }

    /** Devuelve la hora de finalización o {@code null} si se cargó sin ella. */
    public LocalTime getHoraFin() {
        return horaFin;
    }

    /**
     * Asigna la hora de finalización. El servicio y el CSV comprueban su orden respecto al inicio.
     *
     * @param horaFin hora de finalización
     * @throws IllegalArgumentException si la hora es {@code null}
     */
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
