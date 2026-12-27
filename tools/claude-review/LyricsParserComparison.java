import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Gives the same random texts to the lyrics parser of two builds and stops at the first difference.
 * Also checks that hasTimedLine, which only the newer one has, agrees with what the parser finds.
 *
 * Arguments: classes of the earlier build, classes of this one, the Kotlin library, how many texts.
 */
public class LyricsParserComparison {
    /** What lyric files are made of, together with what breaks them. */
    private static final String[] PIECES = {
            "[00:12.34]", "[1:2]", "[01:02:03]", "[123:59.999]", "[00:61.5]", "[ar:Someone]",
            "[offset:250]", "[offset:-1500]", "[offset:+90]", "<00:12.34>", "<1:2>", "<00:13.0>",
            "<b>", "<", ">", "[", "]", " ", "  ", "\t", "\u00a0", "\ufeff", "word", "we met at",
            "\u00e9", "\u65e5\u672c", "\u266a", ":", ".", "12", "[00:12", "00:12]", "\r"};

    public static void main(String[] args) throws Exception {
        Object before = parser(args[0], args[2]);
        Object now = parser(args[1], args[2]);
        Method parseBefore = before.getClass().getMethod("parseSynced", String.class);
        Method parseNow = now.getClass().getMethod("parseSynced", String.class);
        Method hasTimedLine = now.getClass().getMethod("hasTimedLine", String.class);

        Random random = new Random(20261227L);
        int texts = Integer.parseInt(args[3]);
        int timed = 0;
        int withWords = 0;
        int lines = 0;
        for (int i = 0; i < texts; i++) {
            String text = text(random);
            List<?> old = (List<?>) parseBefore.invoke(before, text);
            List<?> current = (List<?>) parseNow.invoke(now, text);
            // The two builds have classes of their own, so their lines are compared as text.
            if (!old.toString().equals(current.toString())) {
                throw new AssertionError("Different for <<" + text + ">>\n" + old + "\n" + current);
            }
            if ((Boolean) hasTimedLine.invoke(now, text) == old.isEmpty()) {
                throw new AssertionError("hasTimedLine is wrong for <<" + text + ">>");
            }
            if (!old.isEmpty()) timed++;
            if (old.toString().contains("LyricWord(")) withWords++;
            lines += old.size();
        }
        System.out.println(texts + " texts, " + timed + " with timed lines, " + withWords
                + " with timed words, " + lines + " lines, all equal");
    }

    private static Object parser(String classes, String library) throws Exception {
        URL[] path = {Path.of(classes).toUri().toURL(), Path.of(library).toUri().toURL()};
        return new URLClassLoader(path, ClassLoader.getPlatformClassLoader())
                .loadClass("com.svartifoss.snfell.common.LyricsParser").getField("INSTANCE").get(null);
    }

    private static String text(Random random) {
        StringBuilder text = new StringBuilder();
        for (int line = random.nextInt(6); line > 0; line--) {
            for (int piece = random.nextInt(8); piece > 0; piece--) {
                text.append(PIECES[random.nextInt(PIECES.length)]);
            }
            text.append(random.nextInt(5) == 0 ? "\r\n" : "\n");
        }
        return text.toString();
    }
}
