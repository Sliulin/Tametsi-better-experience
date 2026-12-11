package tametsimod;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;

final class HintRings {
    private HintRings() {}

    static Chord.Action enabled(Chord.Action action, Feature revealFeature) {
        Feature feature = action == Chord.Action.REVEAL ? revealFeature : Feature.HINT_FLAG;
        return RuntimeOptions.enabled(feature) ? action : Chord.Action.NONE;
    }

    static Ellipse2D ring(Graphics2D graphics, String text, float x, float y) {
        Rectangle2D bounds = graphics.getFont().createGlyphVector(graphics.getFontRenderContext(), text).getVisualBounds();
        double pad = Math.max(2, graphics.getFont().getSize2D() * 0.09);
        double height = (bounds.getHeight() + pad * 2) * Math.sqrt(2);
        double width = Math.max(height, (bounds.getWidth() + pad * 2) * Math.sqrt(2));
        return new Ellipse2D.Double(x + bounds.getCenterX() - width / 2,
                y + bounds.getCenterY() - height / 2, width, height);
    }

    static void draw(Graphics2D graphics, Ellipse2D ring) {
        Graphics2D copy = (Graphics2D) graphics.create();
        try {
            copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            copy.setColor(draw.ColorPresets.AUX_HINT_COLOR);
            copy.setStroke(new BasicStroke(Math.max(1f, graphics.getFont().getSize2D() / 18f)));
            copy.draw(ring);
        } finally { copy.dispose(); }
    }
}
