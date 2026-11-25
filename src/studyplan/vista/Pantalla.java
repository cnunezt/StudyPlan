package studyplan.vista;

import java.awt.GraphicsConfiguration;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import javax.swing.JDialog;

/** Calcula el área útil de un monitor y ajusta ventanas y diálogos a ese espacio. */
final class Pantalla {

    private Pantalla() {
    }

    /** Obtiene el área del monitor de la ventana descontando los bordes reservados por el sistema. */
    static Rectangle areaUtil(Window ventana) {
        GraphicsConfiguration monitor = ventana.getGraphicsConfiguration();
        Rectangle area = new Rectangle(monitor.getBounds());
        Insets bordes = Toolkit.getDefaultToolkit().getScreenInsets(monitor);
        area.x += bordes.left;
        area.y += bordes.top;
        area.width -= bordes.left + bordes.right;
        area.height -= bordes.top + bordes.bottom;
        return area;
    }

    static void ajustarDialogo(JDialog dialogo) {
        Window propietario = dialogo.getOwner();
        Rectangle area = areaUtil(propietario == null ? dialogo : propietario);
        dialogo.setSize(Math.min(dialogo.getWidth(), area.width), Math.min(dialogo.getHeight(), area.height));
        centrar(dialogo, propietario == null ? area : propietario.getBounds(), area);
    }

    /** Centra la ventana respecto de la referencia y limita su posición al área indicada. */
    static void centrar(Window ventana, Rectangle referencia, Rectangle area) {
        int x = referencia.x + (referencia.width - ventana.getWidth()) / 2;
        int y = referencia.y + (referencia.height - ventana.getHeight()) / 2;
        ventana.setLocation(
                Math.max(area.x, Math.min(x, area.x + area.width - ventana.getWidth())),
                Math.max(area.y, Math.min(y, area.y + area.height - ventana.getHeight())));
    }
}
