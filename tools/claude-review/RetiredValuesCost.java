import com.svartifoss.snfell.common.FaceScopedPreferences;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * What the phone app pays at its start to look for retired values, with the settings of a new
 * install. It runs once in a process that has just started, as it does on a phone, so medir.sh
 * starts one process for each result and takes the median.
 *
 * "before" is the search of WearMusicCenter at 653abdfa, written out here because it was private.
 * "after" calls the function that replaced it.
 */
public class RetiredValuesCost {
    private static final String STYLE = "album_art_style";
    private static final List<String> SHAPES = List.of("wear_carousel_card_shape", "wear_note_cover_shape",
            "wear_chat_cover_shape", "wear_metadata_cover_shape", "wear_queue_cover_shape");

    public static void main(String[] args) throws Exception {
        Map<String, Object> settings = new HashMap<>();
        for (String line : Files.readAllLines(Path.of(args[0]))) {
            String[] fields = line.split("\t", -1);
            settings.put(fields[0], fields[1].equals("boolean") ? (Object) Boolean.valueOf(fields[2]) : fields[2]);
        }
        boolean before = args[1].equals("before");
        // Loads the classes, which the rest of the start needs too.
        search(new HashMap<>(Map.of(STYLE + separator() + "split", "cover")), before);

        var threads = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long thread = Thread.currentThread().threadId();
        threads.getThreadAllocatedBytes(thread);
        threads.getCurrentThreadCpuTime();
        long bytes = threads.getThreadAllocatedBytes(thread);
        long time = threads.getCurrentThreadCpuTime();
        int found = search(settings, before);
        time = threads.getCurrentThreadCpuTime() - time;
        bytes = threads.getThreadAllocatedBytes(thread) - bytes;
        System.out.printf(Locale.ROOT, "%s %.2f %d %d%n", args[1], time / 1e6, bytes, found);
    }

    /** SharedPreferences hands out a copy of everything on each read, which the copies stand for. */
    private static int search(Map<String, Object> settings, boolean before) {
        if (!before) {
            Map<String, Object> stored = new HashMap<>(settings);
            return FaceScopedPreferences.INSTANCE.storedKeysOf(List.of(STYLE), stored.keySet()).size()
                    + FaceScopedPreferences.INSTANCE.storedKeysOf(SHAPES, stored.keySet()).size();
        }
        int found = 0;
        for (String key : new HashMap<>(settings).keySet()) {
            if (key.equals(STYLE) || key.startsWith(STYLE + separator())) found++;
        }
        for (Map.Entry<String, Object> entry : new HashMap<>(settings).entrySet()) {
            if (!(entry.getValue() instanceof String)) continue;
            for (String shape : SHAPES) {
                if (entry.getKey().equals(shape) || entry.getKey().startsWith(shape + separator())) {
                    found++;
                    break;
                }
            }
        }
        return found;
    }

    /** Not a constant of this class, or the compiler would join the texts above only once. */
    private static String separator() {
        return String.valueOf(FaceScopedPreferences.SCOPE_SEPARATOR);
    }
}
