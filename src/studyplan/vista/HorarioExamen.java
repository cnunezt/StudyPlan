package studyplan.vista;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import studyplan.modelo.Examen;

/** Presenta horarios de examen con precisión de minutos para las tablas de Swing. */
final class HorarioExamen {

    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("H:mm", Locale.ROOT);

    private HorarioExamen() {
    }

    static String formatear(LocalTime hora) {
        return hora.format(FORMATO_HORA);
    }

    /** Devuelve el intervalo de horas o solo el inicio si el examen carece de hora final. */
    static String formatear(Examen examen) {
        String inicio = formatear(examen.getHoraInicio());
        return examen.getHoraFin() == null ? inicio : inicio + " – " + formatear(examen.getHoraFin());
    }
}
