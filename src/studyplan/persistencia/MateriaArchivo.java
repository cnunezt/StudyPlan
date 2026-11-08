package studyplan.persistencia;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import studyplan.modelo.Materia;

public class MateriaArchivo {

    private static final List<String> ENCABEZADO =
            Arrays.asList("id", "nombre", "profesor", "descripcion");
    private final Path ruta;

    public MateriaArchivo() {
        this(Paths.get("datos", "materias.csv"));
    }

    public MateriaArchivo(Path ruta) {
        if (ruta == null) {
            throw new IllegalArgumentException("La ruta no puede ser null.");
        }
        this.ruta = ruta;
    }

    public List<Materia> cargar() throws IOException {
        BufferedReader lector;
        try {
            lector = Files.newBufferedReader(ruta, StandardCharsets.UTF_8);
        } catch (NoSuchFileException excepcion) {
            return new ArrayList<>();
        }

        List<List<String>> registros;
        try (BufferedReader entrada = lector) {
            registros = CsvUtil.leer(entrada);
        }
        if (registros.isEmpty()) {
            throw new IOException("Registro 1 inválido: el archivo está vacío; falta el encabezado.");
        }
        if (!ENCABEZADO.equals(registros.get(0))) {
            throw new IOException("Registro 1 inválido: se esperaba id,nombre,profesor,descripcion.");
        }

        List<Materia> materias = new ArrayList<>();
        for (int indice = 1; indice < registros.size(); indice++) {
            List<String> campos = registros.get(indice);
            if (campos.size() != 4) {
                throw new IOException("Registro " + (indice + 1) + " inválido: se requieren cuatro campos.");
            }
            materias.add(new Materia(campos.get(0), campos.get(1), campos.get(2), campos.get(3)));
        }
        return materias;
    }

    public void guardar(List<Materia> materias) throws IOException {
        if (materias == null) {
            throw new IOException("La lista de materias no puede ser null.");
        }
        List<List<String>> registros = new ArrayList<>();
        registros.add(ENCABEZADO);
        // Validar y copiar antes de crear el temporal o reemplazar datos.
        for (int indice = 0; indice < materias.size(); indice++) {
            Materia materia = materias.get(indice);
            if (materia == null) {
                throw new IOException("Registro " + (indice + 2) + " inválido: la materia es null.");
            }
            List<String> campos = Arrays.asList(materia.getId(), materia.getNombre(),
                    materia.getProfesor(), materia.getDescripcion());
            if (campos.contains(null)) {
                throw new IOException("Registro " + (indice + 2) + " inválido: hay atributos null.");
            }
            registros.add(campos);
        }

        Path destino = ruta.toAbsolutePath();
        Files.createDirectories(destino.getParent());
        Path temporal = Files.createTempFile(destino.getParent(), "materias-", ".tmp");
        try {
            try (BufferedWriter escritor = Files.newBufferedWriter(temporal, StandardCharsets.UTF_8)) {
                CsvUtil.escribir(escritor, registros);
            }
            // El archivo completo se cierra antes de intentar el reemplazo.
            try {
                Files.move(temporal, destino, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException excepcion) {
                Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException excepcion) {
            try {
                Files.deleteIfExists(temporal);
            } catch (IOException errorLimpieza) {
                excepcion.addSuppressed(errorLimpieza);
            }
            throw excepcion;
        }
    }
}
