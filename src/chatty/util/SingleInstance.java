
package chatty.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.Reader;
import java.io.Writer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Two ways of detecting an already running instance and sending it a message:
 *
 * <p>Port mode (the "-single" launch option): Tries to open a server socket on
 * the given port to check if another instance already did that, in which case
 * it can send a message to the other instance. Otherwise it will keep the
 * server socket open and listen for messages from other instances itself.</p>
 *
 * <p>Lock file mode (the "singleInstance" setting): The running instance holds
 * a lock on a file in the settings directory and listens on an ephemeral port,
 * which is written together with a random token into an info file. A new
 * instance that finds the lock held sends the token and message to that port.
 * </p>
 *
 * @author tduva
 */
public class SingleInstance {
    
    private static final Logger LOGGER = Logger.getLogger(SingleInstance.class.getName());
    
    private static NewInstanceListener listener;

    /**
     * Messages received before a listener was set, delivered once it is set.
     */
    private static final List<String> pendingMessages = new ArrayList<>();

    //==========================
    // Lock file mode
    //==========================

    private static final String LOCK_FILE = "instance.lock";
    private static final String INFO_FILE = "instance.info";
    private static final String ACK = "OK";
    private static final int CONNECT_TIMEOUT = 1000;
    private static final int READ_TIMEOUT = 5000;
    private static final int MAX_MESSAGE_LENGTH = 1024*1024;

    /**
     * Kept referenced while this instance holds the lock, so it isn't released.
     */
    private static FileChannel lockChannel;
    private static FileLock lock;
    private static String token;

    /**
     * Warnings from notifying a locked instance. The first check runs before
     * Logging is set up, so these can be logged again afterwards.
     */
    private static final List<String> notifyWarnings = new ArrayList<>();

    private static void notifyWarning(String message) {
        LOGGER.warning(message);
        synchronized (notifyWarnings) {
            notifyWarnings.add(message);
        }
    }

    /**
     * Returns the warnings that occured while checking for or notifying a
     * locked instance since the last call, and clears them.
     *
     * @return A new list, may be empty
     */
    public static List<String> getAndClearNotifyWarnings() {
        synchronized (notifyWarnings) {
            List<String> result = new ArrayList<>(notifyWarnings);
            notifyWarnings.clear();
            return result;
        }
    }

    /**
     * Checks if another instance holds the lock in the given directory and if
     * so, sends the message to it. If no other instance holds the lock, nothing
     * is sent.
     *
     * @param dir The directory containing the lock file (settings directory)
     * @param message The message to send
     * @return true if another instance holds the lock and acknowledged the
     * message, false otherwise (this instance should start normally)
     */
    public static boolean notifyLockedInstance(Path dir, String message) {
        if (!isLockedByOther(dir)) {
            return false;
        }
        try {
            List<String> info = Files.readAllLines(dir.resolve(INFO_FILE), StandardCharsets.UTF_8);
            if (info.size() < 2) {
                notifyWarning("Invalid instance info file");
                return false;
            }
            int port = Integer.parseInt(info.get(0).trim());
            String fileToken = info.get(1).trim();

            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(
                        InetAddress.getLoopbackAddress(), port), CONNECT_TIMEOUT);
                socket.setSoTimeout(READ_TIMEOUT);
                Writer output = new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8);
                output.write(fileToken);
                output.write("\n");
                output.write(message);
                output.flush();
                socket.shutdownOutput();
                BufferedReader input = new BufferedReader(new InputStreamReader(
                        socket.getInputStream(), StandardCharsets.UTF_8));
                String reply = input.readLine();
                if (ACK.equals(reply)) {
                    LOGGER.info("Notified already running instance (port "+port+"): "+message);
                    return true;
                }
                notifyWarning("Running instance did not acknowledge message (port "+port+")");
            }
        } catch (IOException | NumberFormatException ex) {
            notifyWarning("Error notifying locked instance: "+ex);
        }
        return false;
    }

    /**
     * Checks whether the lock file in the given directory is currently held by
     * another process. Does not keep the lock.
     */
    private static boolean isLockedByOther(Path dir) {
        Path lockFile = dir.resolve(LOCK_FILE);
        if (!Files.exists(lockFile)) {
            return false;
        }
        try (FileChannel channel = FileChannel.open(lockFile,
                StandardOpenOption.WRITE)) {
            FileLock testLock = channel.tryLock();
            if (testLock == null) {
                return true;
            }
            testLock.release();
            return false;
        } catch (OverlappingFileLockException ex) {
            // Held by this JVM, so not another instance
            return false;
        } catch (IOException ex) {
            notifyWarning("Error checking instance lock: "+ex);
            return false;
        }
    }

    /**
     * Acquires the lock file in the given directory and listens on an
     * ephemeral port for messages from other instances. The port and a random
     * token are written into an info file next to the lock file, the token is
     * required for messages to be accepted.
     *
     * @param dir The directory to put the lock file in (settings directory)
     * @return true if this instance now holds the lock, false if the lock is
     * held by another instance or an error occured
     */
    public static synchronized boolean registerLockedInstance(Path dir) {
        if (lock != null) {
            return true;
        }
        FileChannel channel = null;
        try {
            Files.createDirectories(dir);
            channel = FileChannel.open(dir.resolve(LOCK_FILE),
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            FileLock newLock = channel.tryLock();
            if (newLock == null) {
                channel.close();
                return false;
            }

            ServerSocket server = new ServerSocket(0, 0, InetAddress.getLoopbackAddress());
            byte[] newToken = new byte[32];
            new SecureRandom().nextBytes(newToken);
            String tokenString = toHex(newToken);

            try {
                writeInfoFile(dir, server.getLocalPort(), tokenString);
            } catch (IOException ex) {
                server.close();
                throw ex;
            }

            lockChannel = channel;
            lock = newLock;
            token = tokenString;

            Thread thread = new Thread(() -> {
                while (!server.isClosed()) {
                    try {
                        Socket socket = server.accept();
                        handleLockedConnection(socket);
                    } catch (IOException ex) {
                        LOGGER.warning("Error accepting instance connection: "+ex);
                    }
                }
            }, "SingleInstanceLock");
            thread.setDaemon(true);
            thread.start();
            LOGGER.info("Registered instance lock in "+dir+" (port "+server.getLocalPort()+")");
            return true;
        } catch (OverlappingFileLockException ex) {
            closeQuietly(channel);
            return false;
        } catch (IOException ex) {
            LOGGER.warning("Error registering instance lock: "+ex);
            closeQuietly(channel);
            return false;
        }
    }

    private static void writeInfoFile(Path dir, int port, String tokenString) throws IOException {
        Path target = dir.resolve(INFO_FILE);
        Path temp = dir.resolve(INFO_FILE+".tmp");
        Files.deleteIfExists(temp);
        if (FileSystems.getDefault().supportedFileAttributeViews().contains("posix")) {
            Files.createFile(temp, PosixFilePermissions.asFileAttribute(
                    PosixFilePermissions.fromString("rw-------")));
        }
        Files.write(temp, (port+"\n"+tokenString+"\n").getBytes(StandardCharsets.UTF_8));
        try {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /**
     * Reads the token (first line) and message (rest) from the connection and
     * acknowledges and delivers the message if the token is correct.
     */
    private static void handleLockedConnection(Socket socket) {
        try (Socket s = socket) {
            s.setSoTimeout(READ_TIMEOUT);
            Reader reader = new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8);
            StringBuilder b = new StringBuilder();
            int character;
            while ((character = reader.read()) != -1) {
                if (b.length() >= MAX_MESSAGE_LENGTH) {
                    LOGGER.warning("Instance message too long, ignored");
                    return;
                }
                b.append((char) character);
            }
            int split = b.indexOf("\n");
            if (split == -1) {
                LOGGER.warning("Invalid instance message received");
                return;
            }
            String receivedToken = b.substring(0, split);
            if (!token.equals(receivedToken)) {
                LOGGER.warning("Instance message with invalid token received");
                return;
            }
            String message = b.substring(split + 1);
            Writer output = new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8);
            output.write(ACK+"\n");
            output.flush();
            LOGGER.info("Received instance message: "+message);
            deliver(message);
        } catch (IOException ex) {
            LOGGER.warning("Error handling instance connection: "+ex);
        }
    }

    private static String toHex(byte[] data) {
        StringBuilder b = new StringBuilder();
        for (byte d : data) {
            b.append(String.format("%02x", d));
        }
        return b.toString();
    }

    private static void closeQuietly(FileChannel channel) {
        if (channel != null) {
            try {
                channel.close();
            } catch (IOException ex) {
                // Ignore
            }
        }
    }

    //==========================
    // Port mode (-single)
    //==========================

    /**
     * Tries to register the current instance to the given port. The port is
     * used to listen for new instances in case registering succeeds (this is
     * the first instance and the port isn't yet taken by another program).
     * Otherwise no action is performed by this function, but you may use
     * {@link notifyRunningInstance(int, String)} to send info to the already
     * running instance.
     *
     * @param port The port to register
     * @return true if registering succeeded, false when an error occured (most
     * likely the port already taken and another instance already running)
     */
    public static boolean registerInstance(int port) {
        try {
            final ServerSocket server = new ServerSocket(port, 0,
                    InetAddress.getLoopbackAddress());
            Runnable connectionListener = new Runnable() {

                @Override
                public void run() {
                    while (!server.isClosed()) {
                        try {
                            Socket socket = server.accept();
                            handleConnection(socket);
                        } catch (IOException ex) {
                            LOGGER.warning("Error: "+ex);
                            break;
                        }
                    }
                }
            };
            new Thread(connectionListener).start();
            LOGGER.info("Registered port "+port);
        } catch (IOException ex) {
            return false;
        }
        return true;
    }
    
    /**
     * Handles an incoming connection from listening to the registered port.
     * Reads all received text and notifies the listener if there is one.
     *
     * @param socket The Socket to the client to receive data on
     */
    private static void handleConnection(Socket socket) {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        socket.getInputStream(), "UTF-8")
        )) {
            int character;
            StringBuilder b = new StringBuilder();
            while ((character = reader.read()) != -1) {
                b.append((char)character);
            }
            LOGGER.info(String.format("Received instance message: %s [%s]",
                    b.toString(), socket));
            deliver(b.toString());
        } catch (IOException ex) {
            LOGGER.warning("Error handling connection: "+ex);
        }
    }
    
    /**
     * Sends the given message to the given port, where the already running
     * instance should be listening on.
     * 
     * @param port The port to send the message to
     * @param message The message to send
     */
    public static void notifyRunningInstance(int port, String message) {
        try {
            LOGGER.info("Notifying already running instance: "+message);
            InetSocketAddress address = new InetSocketAddress(
                    InetAddress.getLoopbackAddress(), port);
            Socket connection = new Socket();
            connection.connect(address, 500);
            try (PrintWriter output = new PrintWriter(
                    new OutputStreamWriter(
                            connection.getOutputStream(), "UTF-8"))) {
                output.print(message);
            }
        } catch (IOException ex) {
            LOGGER.warning("Error notifying instance: "+ex);
        }
    }
    
    /**
     * Sets the listener to send messages about new instances to.
     * 
     * @param listener 
     */
    public static void setNewInstanceListener(NewInstanceListener listener) {
        List<String> pending;
        synchronized (pendingMessages) {
            SingleInstance.listener = listener;
            pending = new ArrayList<>(pendingMessages);
            pendingMessages.clear();
        }
        if (listener != null) {
            for (String message : pending) {
                listener.newInstance(message);
            }
        }
    }

    /**
     * Send the message to the listener, or queue it if none is set yet.
     */
    private static void deliver(String message) {
        NewInstanceListener current;
        synchronized (pendingMessages) {
            current = listener;
            if (current == null) {
                pendingMessages.add(message);
                return;
            }
        }
        current.newInstance(message);
    }
    
    public interface NewInstanceListener {
        
        /**
         * Notifies about a message being received from a new instance.
         * 
         * @param message 
         */
        public void newInstance(String message);
    }
    
    public static final void main(String[] args) {
        // For testing
        
        int port = 12345;
        registerInstance(port);
        notifyRunningInstance(port, "{\"channel\":\"test\"}");
        
        NewInstanceListener listener = new NewInstanceListener() {

            @Override
            public void newInstance(String message) {
                System.out.println(message);
            }
        };
        setNewInstanceListener(listener);
    }
    
}
