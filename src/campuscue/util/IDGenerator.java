package campuscue.util;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Thread-safe generator of readable, unique IDs such as {@code EVT0007}.
 * Each repository owns one generator; while loading, every existing ID is
 * passed to {@link #observe(String)} so new IDs never collide with old ones.
 */
public class IDGenerator {

    private final String prefix;
    private final AtomicInteger counter = new AtomicInteger(0);

    public IDGenerator(String prefix) {
        this.prefix = prefix;
    }

    public String getPrefix() {
        return prefix;
    }

    public void observe(String existingId) {
        if (existingId == null || !existingId.startsWith(prefix)) {
            return;
        }
        try {
            final int n = Integer.parseInt(existingId.substring(prefix.length()));
            counter.accumulateAndGet(n, Math::max);
        } catch (NumberFormatException ignored) {
            // IDs that are not prefix+number cannot collide with generated ones
        }
    }

    public String next() {
        return prefix + String.format("%04d", counter.incrementAndGet());
    }

    public void reset() {
        counter.set(0);
    }
}
