package studyplan.modelo;

// Representa una materia del plan de estudio.
public class Materia {

    private final String id;
    private String nombre;
    private String profesor;
    private String descripcion;

    public Materia(String id, String nombre, String profesor, String descripcion) {
        this.id = id;
        this.nombre = nombre;
        this.profesor = profesor;
        this.descripcion = descripcion;
    }

    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getProfesor() {
        return profesor;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public void setProfesor(String profesor) {
        this.profesor = profesor;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }
}
