package studyplan.vista;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Rectangle;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.Scrollable;

/** Adapta paneles a ventanas pequeñas con desplazamiento cuando el contenido supera el espacio disponible. */
final class ContenidoDesplazable extends JPanel implements Scrollable {

    private final boolean ocuparAltura;

    private ContenidoDesplazable(Component contenido, boolean ocuparAltura) {
        super(new BorderLayout());
        this.ocuparAltura = ocuparAltura;
        setOpaque(false);
        add(contenido, ocuparAltura ? BorderLayout.CENTER : BorderLayout.NORTH);
    }

    /**
     * @param contenido componente que se muestra dentro del área desplazable
     * @param ocuparAltura si el contenido se expande cuando hay altura de sobra
     * @return panel de desplazamiento sin borde y con fondo transparente
     */
    static JScrollPane crear(Component contenido, boolean ocuparAltura) {
        JScrollPane desplazamiento = new JScrollPane(new ContenidoDesplazable(contenido, ocuparAltura));
        desplazamiento.setBorder(BorderFactory.createEmptyBorder());
        desplazamiento.getViewport().setOpaque(false);
        desplazamiento.setOpaque(false);
        return desplazamiento;
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension preferido = super.getPreferredSize();
        Dimension minimo = getMinimumSize();
        return new Dimension(Math.max(preferido.width, minimo.width), Math.max(preferido.height, minimo.height));
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return getParent() instanceof JViewport && getParent().getWidth() >= getMinimumSize().width;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return ocuparAltura && getParent() instanceof JViewport && getParent().getHeight() >= getPreferredSize().height;
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientacion, int direccion) {
        return 16;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int orientacion, int direccion) {
        int longitud = orientacion == javax.swing.SwingConstants.VERTICAL ? visible.height : visible.width;
        return Math.max(16, longitud - 16);
    }
}
