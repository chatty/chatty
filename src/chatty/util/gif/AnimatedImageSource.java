
package chatty.util.gif;

import chatty.util.ElapsedTime;
import java.awt.Dimension;
import java.awt.image.ColorModel;
import java.awt.image.ImageConsumer;
import java.awt.image.ImageProducer;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.logging.Logger;

/**
 * An ImageProducer for animated images.
 * 
 * @author tduva
 */
public class AnimatedImageSource implements ImageProducer {
    
    private static final Logger LOGGER = Logger.getLogger(AnimatedImageSource.class.getName());
    
    private static final int INACTIVITY_SECONDS = 5;
    
    /**
     * Consumers may remove themselves while being sent a frame. This happens in
     * the same thread, so synchronization doesn't prevent modification during
     * iteration. This Set is only copied when consumers are added or removed.
     * Not sure if this issue actually happens in practice, but just to be sure.
     */
    private final Set<ImageConsumer> consumers = new CopyOnWriteArraySet<>();

    private final AnimatedImage image;
    private final int width;
    private final int height;
    private final ColorModel colorModel;
    
    private int[] pixels;
    private int currentFrame = -1;
    private Thread thread;
    private ElapsedTime noConsumersTime;
    private boolean errorOccured;
    private long lastFrameSent;
    
    public AnimatedImageSource(AnimatedImage image) {
        this.image = image;
        Dimension size = image.getSize();
        width = size.width;
        height = size.height;
        colorModel = ColorModel.getRGBdefault();
    }

    //==========================
    // Interface
    //==========================
    @Override
    public void startProduction(ImageConsumer ic) {
        addConsumer(ic);
    }
    
    @Override
    public synchronized void addConsumer(ImageConsumer ic) {
        if (isConsumer(ic)) {
            return;
        }
        consumers.add(ic);
        initConsumer(ic);
        sendFrame(ic);
        startThread();
    }
    
    @Override
    public synchronized void removeConsumer(ImageConsumer ic) {
        consumers.remove(ic);
    }
    
    @Override
    public synchronized boolean isConsumer(ImageConsumer ic) {
        return consumers.contains(ic);
    }
    
    @Override
    public void requestTopDownLeftRightResend(ImageConsumer ic) {
        // Empty
    }
    
    public AnimatedImage getAnimatedImage() {
        return image;
    }
    
    //==========================
    // Frame updates
    //==========================
    
    public static volatile int ANIMATION_PAUSE = -1;
    
    private void startThread() {
        if (errorOccured) {
            return;
        }
        if (thread == null || !thread.isAlive()) {
            thread = new Thread(() -> {
                do {
                    if (isActive()) {
                        nextFrame();
                    }
                    else {
                        // Animation is paused, switch frame if necessary
                        int pauseFrame = 0;
                        switch (ANIMATION_PAUSE) {
                            case 0:
                                pauseFrame = 0;
                                break;
                            case 1:
                                pauseFrame = currentFrame;
                                break;
                            case 2:
                                pauseFrame = image.getPreferredPauseFrame();
                                break;
                        }
                        
                        // If it hadn't played yet could be -1 from currentFrame
                        if (pauseFrame < 0) {
                            pauseFrame = 0;
                        }
                        
                        if (pauseFrame != currentFrame || !hasPixels()) {
                            currentFrame = pauseFrame - 1;
                            nextFrame();
                        }
                        else if (shouldSendDummyFrame()) {
                            /**
                             * When paused still send frames from time to time
                             * since otherwise removeConsumer() won't be called
                             * when the image is no longer displayed.
                             */
                            sendFrame();
                        }
                    }
                    try {
                        Thread.sleep(getDelay());
                    }
                    catch (InterruptedException ex) {
                        // Do nothing
                    }
                    if (checkStopThread() || Thread.interrupted()) {
                        threadStopped();
                        return;
                    }
                } while (true);
            }, "AnimatedImage"+(image.getName() != null ? "-"+image.getName() : ""));
            thread.setDaemon(true);
            // ImageFetcher is setting a lower priority, so may make sense?
            thread.setPriority(2);
            thread.start();
        }
    }
    
    private synchronized int getDelay() {
        return image.getDelay(currentFrame);
    }
    
    private synchronized boolean isActive() {
        return ANIMATION_PAUSE == -1;
    }
    
    private synchronized boolean hasPixels() {
        return pixels != null;
    }
    
    /**
     * Check if enough time has passed with no consumers registered for the
     * thread to stop.
     * 
     * @return 
     */
    private synchronized boolean checkStopThread() {
        if (errorOccured) {
            return true;
        }
        if (!consumers.isEmpty()) {
            noConsumersTime = null;
            return false;
        }
        if (noConsumersTime == null) {
            noConsumersTime = new ElapsedTime(true);
        }
        return noConsumersTime.secondsElapsed(INACTIVITY_SECONDS);
    }
    
    private synchronized void threadStopped() {
        thread = null;
        pixels = null;
    }
    
    /**
     * Load the next frame and send to all consumers.
     */
    private synchronized void nextFrame() {
        // Load new current frame
        currentFrame = (currentFrame + 1) % image.getFrameCount();
        if (pixels == null) {
            pixels = new int[width * height];
        }
        try {
            image.getFrame(currentFrame, pixels);
        }
        catch (Exception ex) {
            /**
             * This usually shouldn't happen, since the image at this point
             * would already have been parsed and now just the cached frames
             * being retrieved, but just in case.
             */
            LOGGER.warning(String.format("Error getting %s frame: %s",
                    image.getName(), ex));
            errorOccured = true;
        }
        
        sendFrame();
    }
    
    private synchronized void sendFrame() {
        // Send current frame to all
        for (ImageConsumer ic : consumers) {
            sendFrame(ic);
        }
        lastFrameSent = System.currentTimeMillis();
    }
    
    /**
     * Send the currently loaded frame (if any) to the given consumer.
     * 
     * @param ic 
     */
    private void sendFrame(ImageConsumer ic) {
        if (pixels == null) {
            return;
        }
        if (isConsumer(ic)) {
            ic.setPixels(0, 0, width, height, colorModel, pixels, 0, width);
        }
        if (isConsumer(ic)) {
            if (image.getFrameCount() == 1) {
                /**
                 * This class is only for animated images, but just in case only
                 * one frame is available, this would probably cause the
                 * consumer to unregister themselves, which would then
                 * eventually cause the thread to stop.
                 */
                ic.imageComplete(ImageConsumer.STATICIMAGEDONE);
            }
            else {
                ic.imageComplete(ImageConsumer.SINGLEFRAMEDONE);
            }
        }
    }
    
    private synchronized boolean shouldSendDummyFrame() {
        return System.currentTimeMillis() - lastFrameSent > INACTIVITY_SECONDS*1000*4;
    }
    
    //==========================
    // Other
    //==========================
    
    private void initConsumer(ImageConsumer ic) {
        if (isConsumer(ic)) {
            ic.setDimensions(width, height);
        }
        if (isConsumer(ic)) {
            ic.setColorModel(colorModel);
        }
        if (isConsumer(ic)) {
            if (image.getFrameCount() == 1) {
                ic.setHints(
                          ImageConsumer.TOPDOWNLEFTRIGHT
                        | ImageConsumer.COMPLETESCANLINES
                        | ImageConsumer.SINGLEPASS
                        | ImageConsumer.SINGLEFRAME);
            }
            else {
                ic.setHints(
                          ImageConsumer.TOPDOWNLEFTRIGHT
                        | ImageConsumer.COMPLETESCANLINES);
            }
        }
    }
    
}
