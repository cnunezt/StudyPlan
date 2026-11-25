package studyplan.persistencia;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import studyplan.modelo.Configuracion;

/** Lee y guarda la preferencia de recordatorios como una propiedad de texto en UTF-8. */
public class ConfiguracionArchivo {

    private static final String DIAS_RECORDATORIOS = "diasRecordatorios";
    private final Path ruta;

    public ConfiguracionArchivo() {
        this(RutaDatos.directorio().resolve("configuracion.txt"));
    }

    /**
     * Usa una ruta de configuración explícita.
     *
     * @param ruta archivo de propiedades
     * @throws IllegalArgumentException si la ruta es {@code null}
     */
    public ConfiguracionArchivo(Path ruta) {
        if (ruta == null) {
            throw new IllegalArgumentException("La ruta no puede ser null.");
        }
        this.ruta = ruta;
    }

    /**
     * Lee y valida la propiedad {@code diasRecordatorios}.
     *
     * @return preferencia guardada o valor predeterminado si el archivo no existe
     * @throws IOException si el archivo existente no se puede leer o la propiedad es inválida
     */
    public Configuracion cargar() throws IOException {
        BufferedReader lector;
        try {
            lector = Files.newBufferedReader(ruta, StandardCharsets.UTF_8);
        } catch (NoSuchFileException excepcion) {
            return new Configuracion();
        }

        Properties propiedades = new Properties();
        try (BufferedReader entrada = lector) {
            propiedades.load(entrada);
        } catch (IllegalArgumentException excepcion) {
            throw new IOException("El archivo de configuración tiene un formato inválido.", excepcion);
        }

        String valor = propiedades.getProperty(DIAS_RECORDATORIOS);
        if (valor == null) {
            throw new IOException("Falta la propiedad diasRecordatorios en el archivo de configuración.");
        }

        try {
            return new Configuracion(Integer.parseInt(valor.trim()));
        } catch (NumberFormatException excepcion) {
            throw new IOException("diasRecordatorios debe ser un número entero.", excepcion);
        } catch (IllegalArgumentException excepcion) {
            throw new IOException(excepcion.getMessage(), excepcion);
        }
    }

    /**
     * Comprueba que la configuración anterior se pueda leer, crea el directorio padre
     * si hace falta y escribe un temporal junto al destino. Exige que el movimiento
     * de reemplazo sea atómico.
     *
     * @param configuracion preferencia que se guardará
     * @throws IOException si es nula, la configuración anterior es inválida o falla la escritura
     *         o el reemplazo, incluido el caso en que no se admite el movimiento atómico
     */
    public void guardar(Configuracion configuracion) throws IOException {
        if (configuracion == null) {
            throw new IOException("La configuración no puede ser null.");
        }
        // Si ya existe una configuración, comprobar que se puede leer antes de reemplazarla.
        cargar();

        Path destino = ruta.toAbsolutePath();
        Files.createDirectories(destino.getParent());
        Path temporal = Files.createTempFile(destino.getParent(), "configuracion-", ".tmp");
        try {
            try (BufferedWriter escritor = Files.newBufferedWriter(temporal, StandardCharsets.UTF_8)) {
                escritor.write(DIAS_RECORDATORIOS + "=" + configuracion.getDiasRecordatorios());
                escritor.newLine();
            }
            Files.move(temporal, destino, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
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
