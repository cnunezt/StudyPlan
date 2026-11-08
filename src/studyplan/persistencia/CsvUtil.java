package studyplan.persistencia;

import java.io.IOException;
import java.io.PushbackReader;
import java.io.Reader;
import java.io.Writer;
import java.util.ArrayList;
import java.util.List;

// La codificación se elige al abrir el Reader o Writer.
public final class CsvUtil {

    private CsvUtil() {
    }

    public static List<List<String>> leer(Reader lector) throws IOException {
        PushbackReader entrada = new PushbackReader(lector, 1);
        List<List<String>> registros = new ArrayList<>();
        List<String> campos = new ArrayList<>();
        StringBuilder campo = new StringBuilder();
        boolean entreComillas = false;
        boolean comillasCerradas = false;
        boolean registroIniciado = false;
        int valor;

        while ((valor = entrada.read()) != -1) {
            char caracter = (char) valor;
            registroIniciado = true;

            if (entreComillas) {
                if (caracter == '"') {
                    entreComillas = false;
                    comillasCerradas = true;
                } else {
                    // Dentro de comillas se conservan incluso CR y LF.
                    campo.append(caracter);
                }
                continue;
            }

            if (comillasCerradas && caracter == '"') {
                campo.append('"');
                entreComillas = true;
                comillasCerradas = false;
            } else if (caracter == ',') {
                campos.add(campo.toString());
                campo.setLength(0);
                comillasCerradas = false;
            } else if (caracter == '\r' || caracter == '\n') {
                if (caracter == '\r') {
                    int siguiente = entrada.read();
                    if (siguiente != '\n' && siguiente != -1) {
                        entrada.unread(siguiente);
                    }
                }
                campos.add(campo.toString());
                registros.add(campos);
                campos = new ArrayList<>();
                campo.setLength(0);
                comillasCerradas = false;
                registroIniciado = false;
            } else if (comillasCerradas) {
                throw error(registros.size() + 1, "carácter inesperado después de cerrar comillas");
            } else if (caracter == '"') {
                if (campo.length() != 0) {
                    throw error(registros.size() + 1, "comillas dentro de un campo sin entrecomillar");
                }
                entreComillas = true;
            } else {
                campo.append(caracter);
            }
        }

        if (entreComillas) {
            throw error(registros.size() + 1, "campo con comillas sin cerrar");
        }
        if (registroIniciado) {
            // También se añade el último campo cuando está vacío.
            campos.add(campo.toString());
            registros.add(campos);
        }
        return registros;
    }

    public static void escribir(Writer escritor, List<List<String>> registros) throws IOException {
        if (registros == null) {
            throw new IOException("La lista de registros no puede ser null.");
        }
        for (int numero = 0; numero < registros.size(); numero++) {
            List<String> campos = registros.get(numero);
            if (campos == null || campos.isEmpty()) {
                throw error(numero + 1, "se requiere al menos un campo");
            }
            for (int indice = 0; indice < campos.size(); indice++) {
                String campo = campos.get(indice);
                if (campo == null) {
                    throw error(numero + 1, "un campo es null");
                }
                if (indice > 0) {
                    escritor.write(',');
                }
                boolean requiereComillas = campo.indexOf(',') >= 0 || campo.indexOf('"') >= 0
                        || campo.indexOf('\r') >= 0 || campo.indexOf('\n') >= 0;
                if (requiereComillas) {
                    escritor.write('"');
                    escritor.write(campo.replace("\"", "\"\""));
                    escritor.write('"');
                } else {
                    escritor.write(campo);
                }
            }
            escritor.write('\n');
        }
    }

    private static IOException error(int registro, String detalle) {
        return new IOException("CSV inválido en el registro " + registro + ": " + detalle + ".");
    }
}
