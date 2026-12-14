
package chatty.util.gif;

import java.awt.Dimension;
import java.awt.image.ColorModel;
import java.awt.image.ImageConsumer;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.Test;
import static org.junit.Assert.*;

public class AnimatedImageSourceTest {
    
    /**
     * Consumers removing themselves while receiving a frame should not stop the
     * animation for the others.
     */
    @Test
    public void testRemoveConsumerDuringFrame() throws InterruptedException {
        AnimatedImageSource source = new AnimatedImageSource(new TestImage());
        List<TestConsumer> consumers = new ArrayList<>();
        // Remove one after the other, so it doesn't depend on iteration order
        for (int i = 0; i < 5; i++) {
            TestConsumer consumer = new TestConsumer(source, 5 + i * 5);
            consumers.add(consumer);
            source.addConsumer(consumer);
        }
        for (TestConsumer consumer : consumers) {
            assertTrue("Animation stopped", consumer.done.await(5, TimeUnit.SECONDS));
            assertFalse(source.isConsumer(consumer));
        }
    }
    
    private static class TestConsumer implements ImageConsumer {
        
        private final AnimatedImageSource source;
        private final int removeAfter;
        private final CountDownLatch done = new CountDownLatch(1);
        private int frames;
        
        TestConsumer(AnimatedImageSource source, int removeAfter) {
            this.source = source;
            this.removeAfter = removeAfter;
        }

        @Override
        public void imageComplete(int status) {
            frames++;
            if (frames == removeAfter) {
                source.removeConsumer(this);
                done.countDown();
            }
        }

        @Override
        public void setDimensions(int width, int height) { }

        @Override
        public void setProperties(Hashtable<?, ?> props) { }

        @Override
        public void setColorModel(ColorModel model) { }

        @Override
        public void setHints(int hintflags) { }

        @Override
        public void setPixels(int x, int y, int w, int h, ColorModel model, byte[] pixels, int off, int scansize) { }

        @Override
        public void setPixels(int x, int y, int w, int h, ColorModel model, int[] pixels, int off, int scansize) { }
        
    }
    
    private static class TestImage implements AnimatedImage {

        @Override
        public void getFrame(int frame, int[] pixels) { }

        @Override
        public int getFrameCount() {
            return 3;
        }

        @Override
        public int getDelay(int frame) {
            return 10;
        }

        @Override
        public Dimension getSize() {
            return new Dimension(2, 2);
        }

        @Override
        public String getName() {
            return "test";
        }

        @Override
        public int getPreferredPauseFrame() {
            return 0;
        }
        
    }
    
}
