import com.svartifoss.snfell.WatchPreferenceSnapshot;
import com.svartifoss.snfell.WatchPreferenceSyncCoordinatorKt;
import com.svartifoss.snfell.common.ThemeAppearance;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/**
 * What one snapshot of the settings costs, with the settings of a new install.
 *
 * The first argument is a file with one setting per line (key, type and value, separated by tabs),
 * which medir.sh writes from default_config.json. With the classes of an earlier build in front in
 * the class path, the same program measures that build.
 */
public class SnapshotCost {
    private static final com.sun.management.ThreadMXBean THREADS =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    private static final int WARM_UP = 500;
    private static final int RUNS = 151;

    private static Object result;

    public static void main(String[] args) throws Exception {
        Map<String, Object> stored = new HashMap<>();
        for (String line : Files.readAllLines(Path.of(args[0]))) {
            String[] fields = line.split("\t", -1);
            stored.put(fields[0], fields[1].equals("boolean") ? (Object) Boolean.valueOf(fields[2]) : fields[2]);
        }
        stored.put("wear_screen_face", "expressive");

        WatchPreferenceSnapshot snapshot = snapshot(stored);
        System.out.println(stored.size() + " settings stored, " + snapshot.getValues().size() + " sent, "
                + snapshot.getDroppedScopes().size() + " layouts left out, hash " + snapshot.getValues().hashCode());
        Map<String, Object> last = new HashMap<>(snapshot.getValues());
        measure("one snapshot", () -> snapshot(new HashMap<>(stored)));
        measure("comparison with the last one", () -> last.equals(snapshot.getValues()));
    }

    /** The same calls WatchPreferenceSyncCoordinator makes for each publication. */
    private static WatchPreferenceSnapshot snapshot(Map<String, Object> stored) {
        Map<String, Object> all = WatchPreferenceSyncCoordinatorKt.phoneAccentForWatchSnapshot(stored);
        List<String> faces = new ArrayList<>(ThemeAppearance.INSTANCE.getALLOWED_BASE_FACES());
        WatchPreferenceSnapshot snapshot = WatchPreferenceSyncCoordinatorKt.selectWatchPreferenceSnapshot(
                all, WatchPreferenceSyncCoordinatorKt.activeWatchAppearanceScope(all),
                WatchPreferenceSyncCoordinatorKt.WATCH_SNAPSHOT_SCOPE_BUDGET_BYTES, faces);
        result = WatchPreferenceSyncCoordinatorKt.estimateWatchPreferenceSnapshotBytes(snapshot.getValues());
        return snapshot;
    }

    private static void measure(String name, Supplier<Object> work) {
        for (int i = 0; i < WARM_UP; i++) result = work.get();
        long thread = Thread.currentThread().threadId();
        long[] times = new long[RUNS];
        long[] bytes = new long[RUNS];
        for (int i = 0; i < RUNS; i++) {
            long allocated = THREADS.getThreadAllocatedBytes(thread);
            long time = THREADS.getCurrentThreadCpuTime();
            result = work.get();
            times[i] = THREADS.getCurrentThreadCpuTime() - time;
            bytes[i] = THREADS.getThreadAllocatedBytes(thread) - allocated;
        }
        Arrays.sort(times);
        Arrays.sort(bytes);
        System.out.printf(Locale.ROOT, "  %-30s %7.3f ms of CPU %,12d bytes%n",
                name, times[RUNS / 2] / 1e6, bytes[RUNS / 2]);
    }
}
