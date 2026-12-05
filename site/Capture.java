import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

/**
 * 2026: runs the real checkout (runner.ApplicationRunner) with prepared input and prints every input line at the
 * moment the program reads it, as "> line". Piped input is not echoed by a terminal, so without this a recorded
 * session would show the questions without the answers.
 *
 *   java -cp SelfServiceCheckout/target/classes site/Capture.java "2|1-2_3-6|N|N" [program arguments...]
 *
 * The first argument is the input, lines separated by "|". Used by ./run.sh demo and by site/capture.py.
 */
public class Capture {

    public static void main(String[] args) throws Exception {
        Deque<String> lines = new ArrayDeque<>(Arrays.asList(args[0].split("\\|", -1)));
        if (args[0].isEmpty()) {
            lines.clear();
        }
        // before the class is loaded: ApplicationRunner creates its Scanner(System.in) in a static field
        System.setIn(new EchoInput(lines));
        try {
            Class.forName("runner.ApplicationRunner")
                    .getMethod("main", String[].class)
                    .invoke(null, (Object) Arrays.copyOfRange(args, 1, args.length));
        } catch (InvocationTargetException e) {
            // the exception of the program itself, as "java -jar" would print it (not wrapped by reflection)
            Throwable cause = e.getCause();
            if (cause instanceof Exception) {
                throw (Exception) cause;
            }
            throw (Error) cause;
        }
    }

    /** gives the program one line per read() call and prints it first; available() is 0 between lines,
     *  so the Scanner does not read ahead and the echo comes right after the question */
    private static final class EchoInput extends InputStream {
        private final Deque<String> lines;
        private byte[] current = new byte[0];
        private int pos;

        EchoInput(Deque<String> lines) {
            this.lines = lines;
        }

        private boolean next() {
            if (pos < current.length) {
                return true;
            }
            if (lines.isEmpty()) {
                return false;
            }
            String line = lines.poll();
            System.out.println("> " + line);
            current = (line + "\n").getBytes(StandardCharsets.UTF_8);
            pos = 0;
            return true;
        }

        @Override
        public int read() {
            return next() ? current[pos++] & 0xFF : -1;
        }

        @Override
        public int read(byte[] b, int off, int len) {
            if (len == 0) {
                return 0;
            }
            if (!next()) {
                return -1;
            }
            int n = Math.min(len, current.length - pos);
            System.arraycopy(current, pos, b, off, n);
            pos += n;
            return n;
        }

        @Override
        public int available() {
            return current.length - pos;
        }
    }
}
