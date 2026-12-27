import java.io.*;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Random;
import com.sun.management.ThreadMXBean;
import com.svartifoss.snfell.common.FontTransferKt;
import kotlin.io.ByteStreamsKt;

public class FontCopyAllocation {
    static final ThreadMXBean MX = (ThreadMXBean) ManagementFactory.getThreadMXBean();
    static long sample(boolean streaming, int limit, File inFile, File outFile) throws Exception {
        long begin = MX.getCurrentThreadAllocatedBytes();
        long copied;
        try (FileInputStream in = new FileInputStream(inFile);
             FileOutputStream out = new FileOutputStream(outFile)) {
            if (streaming) {
                copied = FontTransferKt.copyFontTo(in, out, limit, false);
            } else {
                byte[] bytes = ByteStreamsKt.readBytes(in);
                out.write(bytes);
                copied = bytes.length;
            }
        }
        long allocation = MX.getCurrentThreadAllocatedBytes() - begin;
        if (copied != limit || Files.mismatch(inFile.toPath(), outFile.toPath()) != -1) {
            throw new AssertionError("copy differs");
        }
        return allocation;
    }
    public static void main(String[] args) throws Exception {
        MX.setThreadAllocatedMemoryEnabled(true);
        File inFile = File.createTempFile("source", ".dat", new File(args[0]));
        File outFile = File.createTempFile("staged", ".dat", new File(args[0]));
        try {
            for (int size : new int[] {2*1024*1024,4*1024*1024}) {
                byte[] data = new byte[size];
                new Random(629).nextBytes(data);
                Files.write(inFile.toPath(), data);
                long[] before = new long[9], after = new long[9];
                for(int i=-3;i<9;i++) {
                    long old = sample(false, size, inFile, outFile), revised = sample(true, size, inFile, outFile);
                    if(i>=0) { before[i]=old; after[i]=revised; }
                }
                Arrays.sort(before); Arrays.sort(after);
                System.out.printf("file %d, Java bytes allocated (median of 9), readBytes %d vs copyFontTo %d, outputs identical%n", size, before[4], after[4]);
            }
        } finally {
            inFile.delete();
            outFile.delete();
        }
    }
}
