package studyplan.vista;

import java.awt.Dimension;
import java.awt.FontMetrics;
import javax.swing.JTable;
import javax.swing.JViewport;
import javax.swing.table.TableColumn;
import javax.swing.table.TableModel;

/** Ajusta el tamaño de las columnas al espacio disponible y permite desplazar la tabla en ventanas estrechas. */
final class TablaAdaptable extends JTable {

    TablaAdaptable(TableModel modelo) {
        super(modelo);
        setAutoResizeMode(AUTO_RESIZE_ALL_COLUMNS);
        setFillsViewportHeight(true);
    }

    /** Aplica los anchos mínimos en el orden de las columnas y reserva espacio para los encabezados. */
    void ajustarColumnas(int... anchos) {
        FontMetrics encabezado = getTableHeader().getFontMetrics(getTableHeader().getFont());
        for (int indice = 0; indice < anchos.length; indice++) {
            TableColumn columna = getColumnModel().getColumn(indice);
            int ancho = Math.max(anchos[indice], encabezado.stringWidth(getColumnName(indice)) + 28);
            columna.setMinWidth(ancho);
            columna.setPreferredWidth(ancho);
        }
        setRowHeight(Math.max(28, getFontMetrics(getFont()).getHeight() + 8));
    }

    void mostrarFilas(int filas) {
        setPreferredScrollableViewportSize(new Dimension(0, filas * getRowHeight()));
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return getParent() instanceof JViewport && getParent().getWidth() >= getPreferredSize().width;
    }
}
