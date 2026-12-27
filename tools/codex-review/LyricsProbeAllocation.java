import com.sun.management.ThreadMXBean;
import com.svartifoss.snfell.common.LyricsParser;
import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.Locale;

/** Compares two ways to answer the same yes/no question on synthetic input. */
public class LyricsProbeAllocation {
    private static final ThreadMXBean MX = (ThreadMXBean) ManagementFactory.getThreadMXBean();
    private static final LyricsParser PARSER = LyricsParser.INSTANCE;

    private static long measure(String input, boolean probe, boolean expected) {
        long start = MX.getCurrentThreadAllocatedBytes();
        boolean answer = probe ? PARSER.hasTimedLine(input) : !PARSER.parseSynced(input).isEmpty();
        long allocated = MX.getCurrentThreadAllocatedBytes() - start;
        if (answer != expected) throw new AssertionError("Unexpected timing result");
        return allocated;
    }

    public static void main(String[] args) {
        MX.setThreadAllocatedMemoryEnabled(true);
        for (boolean timed : new boolean[] {true, false}) {
            StringBuilder data = new StringBuilder("[offset:100]\n");
            for (int row = 0; row < 300; row++) {
                if (timed) data.append(String.format(Locale.ROOT, "[%02d:%02d.00]", row / 60, row % 60));
                data.append("row ").append(row).append('\n');
            }
            String input = data.toString();
            long[] full = new long[15];
            long[] probe = new long[15];
            for (int i = -5; i < full.length; i++) {
                long parseBytes = measure(input, false, timed);
                long probeBytes = measure(input, true, timed);
                if (i >= 0) {
                    full[i] = parseBytes;
                    probe[i] = probeBytes;
                }
            }
            Arrays.sort(full);
            Arrays.sort(probe);
            System.out.printf("300 rows, timed=%s, median bytes in 15 runs, parseSynced=%d, hasTimedLine=%d%n",
                    timed, full[7], probe[7]);
        }
    }
}
