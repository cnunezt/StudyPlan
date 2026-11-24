package studyplan.modelo;

public final class Configuracion {

    public static final int DIAS_MINIMOS = 1;
    public static final int DIAS_MAXIMOS = 30;
    public static final int DIAS_PREDETERMINADOS = 7;
    private final int diasRecordatorios;

    public Configuracion() {
        this(DIAS_PREDETERMINADOS);
    }

    public Configuracion(int diasRecordatorios) {
        if (diasRecordatorios < DIAS_MINIMOS || diasRecordatorios > DIAS_MAXIMOS) {
            throw new IllegalArgumentException("diasRecordatorios debe estar entre 1 y 30.");
        }
        this.diasRecordatorios = diasRecordatorios;
    }

    // El periodo incluye hoy: 1 significa solo hoy.
    public int getDiasRecordatorios() {
        return diasRecordatorios;
    }
}
