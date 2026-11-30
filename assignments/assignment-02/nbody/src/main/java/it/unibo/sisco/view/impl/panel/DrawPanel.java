package it.unibo.sisco.view.impl.panel;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.util.List;
import java.util.Objects;

import javax.swing.AbstractAction;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

/**
 * Panel that draws the bodies of the simulation as circles, centred on the
 * origin. The UP and DOWN arrow keys zoom in and out.
 *
 * <p>
 * Positions and radii are normalized: the range [-1, 1] covers the smaller
 * side of the panel (minus a margin) at zoom 1. It must be accessed only from
 * the Event Dispatch Thread.
 *
 * @serial exclude
 */
public final class DrawPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final double ZOOM_IN = 1.1;
    private static final double ZOOM_OUT = 0.9;
    private static final int MARGIN = 20;
    private static final int TEXT_X = 2;
    private static final int COMMANDS_Y = 20;

    private transient List<BodyShape> shapes = List.of();
    private double scale = 1;

    /**
     * Creates the simulation panel.
     */
    public DrawPanel() {
        super();
        this.setBackground(Color.WHITE);
        this.getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_UP, 0), "zoomIn");
        this.getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, 0), "zoomOut");
        this.getActionMap().put("zoomIn", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(final ActionEvent e) {
                DrawPanel.this.scale *= ZOOM_IN;
                DrawPanel.this.repaint();
            }
        });
        this.getActionMap().put("zoomOut", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(final ActionEvent e) {
                DrawPanel.this.scale *= ZOOM_OUT;
                DrawPanel.this.repaint();
            }
        });
        this.setFocusable(true);
        this.setFocusTraversalKeysEnabled(false);
    }

    /**
     * Updates the stage to draw. The caller is responsible for repainting.
     *
     * @param newShapes the bodies to draw
     */
    public void display(final List<BodyShape> newShapes) {
        this.shapes = List.copyOf(Objects.requireNonNull(newShapes));
    }

    /*
     * The shapes are a snapshot of a single step and are not serialized: a
     * deserialized panel starts empty, until the next step is displayed.
     */
    private void readObject(final ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        this.shapes = List.of();
    }

    @Override
    protected void paintComponent(final Graphics g) {
        super.paintComponent(g);
        final Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setColor(Color.BLACK);

        final double half = Math.min(this.getWidth(), this.getHeight()) / 2.0 - MARGIN;
        final double centerX = this.getWidth() / 2.0;
        final double centerY = this.getHeight() / 2.0;
        final double k = half * this.scale;

        for (final BodyShape b : this.shapes) {
            final int radius = Math.max(1, (int) (b.radius() * k));
            final int x = (int) (centerX + b.x() * k) - radius;
            final int y = (int) (centerY - b.y() * k) - radius;
            g2.drawOval(x, y, radius * 2, radius * 2);
        }

        g2.drawString("Zoom: UP / DOWN", TEXT_X, COMMANDS_Y);
    }
}
