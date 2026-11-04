package studyplan;

import javax.swing.SwingUtilities;
import studyplan.vista.VentanaPrincipal;

public class Main {

    public static void main(String[] argumentos) {
        // Swing crea y actualiza sus componentes en el hilo de eventos.
        SwingUtilities.invokeLater(() -> {
            VentanaPrincipal ventana = new VentanaPrincipal();
            ventana.setVisible(true);
        });
    }
}
