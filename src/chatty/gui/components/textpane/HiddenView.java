
package chatty.gui.components.textpane;

import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.Shape;
import javax.swing.text.BadLocationException;
import javax.swing.text.Element;
import javax.swing.text.Position;
import javax.swing.text.View;

/**
 * Doesn't display anything and takes up no space, but the text is still in the
 * document, so it's included when it's within a selection that is copied.
 */
class HiddenView extends View {
    
    public HiddenView(Element elem) {
        super(elem);
    }
    
    @Override
    public float getPreferredSpan(int axis) {
        return 0;
    }
    
    @Override
    public int getBreakWeight(int axis, float pos, float len) {
        return BadBreakWeight;
    }
    
    @Override
    public void paint(Graphics g, Shape allocation) {
        // Nothing to paint
    }
    
    @Override
    public Shape modelToView(int pos, Shape a, Position.Bias b) throws BadLocationException {
        if (pos < getStartOffset() || pos > getEndOffset()) {
            throw new BadLocationException("Position not in view", pos);
        }
        Rectangle r = a.getBounds();
        return new Rectangle(r.x, r.y, 0, r.height);
    }
    
    @Override
    public int viewToModel(float x, float y, Shape a, Position.Bias[] biasReturn) {
        biasReturn[0] = Position.Bias.Forward;
        return getStartOffset();
    }
    
}
