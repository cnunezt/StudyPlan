package studyplan.servicio;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.UUID;
import studyplan.persistencia.ExamenArchivo;
import studyplan.persistencia.MateriaArchivo;
import studyplan.persistencia.TareaArchivo;

public class RespaldoServicio {

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("uuuu-MM-dd_HHmmss");
    private final Path directorioDatos;

    public RespaldoServicio() {
        this(Paths.get("datos"));
    }

    public RespaldoServicio(Path directorioDatos) {
        if (directorioDatos == null) {
            throw new IllegalArgumentException("La carpeta de datos es obligatoria.");
        }
        this.directorioDatos = directorioDatos;
    }

    /**
     * Crea un respaldo en una carpeta de destino que ya existe.
     * Debe ejecutarse sin escrituras simultáneas sobre los datos. Los tres archivos
     * se leen por separado, por lo que la copia no es una transacción atómica.
     */
    public Path crearRespaldo(Path directorioDestino) throws IOException {
        if (directorioDestino == null) {
            throw new IllegalArgumentException("La carpeta de destino es obligatoria.");
        }
        Path destino = directorioDestino.toAbsolutePath();
        Path temporal;
        try {
            temporal = Files.createTempDirectory(destino, ".StudyPlan-temporal-");
        } catch (IOException excepcion) {
            throw new IOException("El destino del respaldo debe ser una carpeta existente y accesible: "
                    + destino, excepcion);
        }

        try {
            Path materias = temporal.resolve("materias.csv");
            MateriaArchivo materiaArchivo = new MateriaArchivo(materias);
            prepararCsv(materias, () -> materiaArchivo.guardar(Collections.emptyList()), materiaArchivo::cargar);

            Path tareas = temporal.resolve("tareas.csv");
            TareaArchivo tareaArchivo = new TareaArchivo(tareas);
            prepararCsv(tareas, () -> tareaArchivo.guardar(Collections.emptyList()), tareaArchivo::cargar);

            Path examenes = temporal.resolve("examenes.csv");
            ExamenArchivo examenArchivo = new ExamenArchivo(examenes);
            prepararCsv(examenes, () -> examenArchivo.guardar(Collections.emptyList()), examenArchivo::cargar);

            String nombre = "StudyPlan-respaldo-" + LocalDateTime.now().format(FORMATO_FECHA) + "-" + UUID.randomUUID();
            return Files.move(temporal, destino.resolve(nombre));
        } catch (IOException | RuntimeException excepcion) {
            limpiarTemporal(temporal, excepcion);
            throw excepcion;
        }
    }

    private void prepararCsv(Path copia, OperacionCsv crearVacio, OperacionCsv validar) throws IOException {
        Path origen = directorioDatos.resolve(copia.getFileName().toString());
        try {
            if (Files.notExists(origen, LinkOption.NOFOLLOW_LINKS)) {
                crearVacio.ejecutar();
            } else {
                if (!Files.readAttributes(origen, BasicFileAttributes.class).isRegularFile()) {
                    throw new IOException("La ruta de origen no corresponde a un archivo normal.");
                }
                try (InputStream entrada = Files.newInputStream(origen)) {
                    Files.copy(entrada, copia);
                }
            }
            validar.ejecutar();
        } catch (IOException excepcion) {
            throw new IOException("No se pudo copiar o validar " + copia.getFileName() + ": "
                    + excepcion.getMessage(), excepcion);
        }
    }

    private void limpiarTemporal(Path temporal, Exception error) {
        try (DirectoryStream<Path> archivos = Files.newDirectoryStream(temporal)) {
            for (Path archivo : archivos) {
                borrarTemporal(archivo, error);
            }
        } catch (IOException | RuntimeException excepcion) {
            error.addSuppressed(excepcion);
        }
        borrarTemporal(temporal, error);
    }

    private void borrarTemporal(Path ruta, Exception error) {
        try {
            Files.deleteIfExists(ruta);
        } catch (IOException | RuntimeException excepcion) {
            error.addSuppressed(excepcion);
        }
    }

    @FunctionalInterface
    private interface OperacionCsv {
        void ejecutar() throws IOException;
    }
}
