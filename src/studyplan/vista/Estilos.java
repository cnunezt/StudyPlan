package studyplan.vista;

import java.awt.Font;
import java.awt.Toolkit;
import javax.swing.BorderFactory;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.UIManager;
import javax.swing.text.DefaultCaret;

/** Comparte la fuente del sistema y la presentación de las áreas de texto entre las vistas. */
final class Estilos {

    private static final Font FUENTE_SISTEMA = cargarFuente();

    private Estilos() {
    }

    static Font fuente(int estilo, float tamano) {
        return FUENTE_SISTEMA.deriveFont(estilo, tamano);
    }

    static JScrollPane desplazarTexto(JTextArea texto) {
        // Al actualizar un resumen, el cursor no debe desplazar el panel exterior.
        if (texto.getCaret() instanceof DefaultCaret) {
            ((DefaultCaret) texto.getCaret()).setUpdatePolicy(DefaultCaret.NEVER_UPDATE);
        }
        JScrollPane desplazamiento = new JScrollPane(texto);
        desplazamiento.setBorder(BorderFactory.createEmptyBorder());
        desplazamiento.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        desplazamiento.getViewport().setOpaque(false);
        desplazamiento.setOpaque(false);
        return desplazamiento;
    }

    private static Font cargarFuente() {
        Object fuenteWindows = Toolkit.getDefaultToolkit().getDesktopProperty("win.messagebox.font");
        return fuenteWindows instanceof Font ? (Font) fuenteWindows : UIManager.getFont("Label.font");
    }
}
