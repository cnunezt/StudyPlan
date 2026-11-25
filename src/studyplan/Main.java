package studyplan;

import javax.swing.SwingUtilities;
import studyplan.vista.VentanaPrincipal;

/** Punto de entrada de StudyPlan. Crea y muestra la ventana en el hilo de eventos de Swing. */
public class Main {

    public static void main(String[] argumentos) {
        SwingUtilities.invokeLater(() -> {
            VentanaPrincipal ventana = new VentanaPrincipal();
            ventana.setVisible(true);
        });
    }
}
