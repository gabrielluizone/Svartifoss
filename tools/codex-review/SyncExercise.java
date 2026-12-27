import com.svartifoss.snfell.common.WatchPreferenceMessage;
import com.svartifoss.snfell.common.WatchPreferenceSyncProtocol;
import com.svartifoss.snfell.watch.communication.*;
import java.util.*;

class SyncExercise {
    static final Random rng = new Random(20261226);
    static final WatchPreferenceMessage codec = WatchPreferenceMessage.INSTANCE;
    static final Map<String, Object> local = new HashMap<>(Map.of("watchOnly", "saved"));
    static PreferenceSnapshotReconciler receiver = new PreferenceSnapshotReconciler(new PreferenceSyncState());
    static boolean pending() {
        var s = receiver.getState();
        return PreferenceSnapshotReconcilerKt.shouldReadStoredPreferences(s.getSequence(), s.getDurableSequence(), s.getSharedProtocolSeen());
    }
    static void apply(ReceivedPreferenceSnapshot snapshot) {
        var filtered = new HashMap<>(snapshot.getValues());
        filtered.keySet().removeIf(k -> !WatchPreferenceReceiver.INSTANCE.isPreferenceKey(k));
        var safe = snapshot.copy(filtered, snapshot.getSequence(), snapshot.getDurable(), snapshot.getSharedProtocol(), snapshot.getLegacyRevision());
        receiver.receive(safe, local, change -> {
            local.keySet().removeAll(change.getRemovals());
            local.putAll(change.getWrites());
            return true;
        });
    }
    public static void main(String[] args) {
        int truncations = 0;
        ReceivedPreferenceSnapshot old = null;
        for (long seq = 1; seq <= 1000; seq++) {
            var values = new LinkedHashMap<String, Object>();
            values.put(WatchPreferenceSyncProtocol.SEQUENCE_KEY, seq);
            for (int k = 0; k < 80; k++) {
                if (rng.nextBoolean()) continue;
                Object value = switch(rng.nextInt(6)) {
                   case 0 -> rng.nextFloat();
                   case 1 -> rng.nextLong();
                   case 2 -> rng.nextInt();
                   case 3 -> rng.nextBoolean();
                   case 4 -> "São Paulo \u0000 日本語 🎵 " + seq;
                   default -> Set.of("", "pt-BR", "a"+seq);
                };
                values.put("setting_" + k + "@classic", value);
            }
            var plain = codec.encode(seq, values);
            var gzip = codec.encodeCompressed(seq, values);
            for (var bytes: List.of(plain, gzip)) {
                var decoded = codec.decode(bytes);
                if (decoded == null || seq != decoded.getSequence() || !values.equals(decoded.getValues()))
                    throw new AssertionError("round trip " + seq);
                for (int n=0; n<5; n++) {
                    int at = n == 0 ? bytes.length - 1 : rng.nextInt(bytes.length);
                    if (codec.decode(Arrays.copyOf(bytes, at)) != null) throw new AssertionError("cut at " + at + "/" + bytes.length);
                    truncations++;
                }
            }
            var durable = PreferencesReceiverKt.compactPreferenceSnapshot(gzip, seq);
            var message = new ReceivedPreferenceSnapshot(codec.decode(plain).getValues(), seq, false, true, Long.MIN_VALUE);
            if (seq % 2 == 0) {
                apply(message);
                receiver = new PreferenceSnapshotReconciler(receiver.getState());
                if (!pending()) throw new AssertionError("restart");
                if (old != null) apply(old);
                if (!pending()) throw new AssertionError("old changed state");
            }
            apply(durable);
            apply(message);
            if (old != null) apply(old);
            old = durable;
            values.remove(WatchPreferenceSyncProtocol.SEQUENCE_KEY);
            values.put("watchOnly", "saved");
            if (pending() || !local.equals(values)) throw new AssertionError("inventory " + seq);
        }
        System.out.println("OK: 2000 round trips, "+truncations+" truncations, 1000 revisions with out-of-order delivery, 500 receiver restarts");
    }
}
