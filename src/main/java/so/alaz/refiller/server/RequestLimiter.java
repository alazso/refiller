package so.alaz.refiller.server;

import so.alaz.refiller.network.OperationType;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Per-player cooldowns for each operation, plus a cap on operations started in one server tick
 * across all players. Called on the server thread only.
 */
public final class RequestLimiter {
    private final Map<UUID, EnumMap<OperationType, Long>> lastAccepted = new HashMap<>();
    private long currentTick = Long.MIN_VALUE;
    private int startedThisTick;

    public boolean tryAcquire(UUID player, OperationType operation, long tick, int cooldownTicks, int maxPerTick) {
        if (tick != currentTick) {
            currentTick = tick;
            startedThisTick = 0;
        }
        if (startedThisTick >= maxPerTick) {
            return false;
        }
        EnumMap<OperationType, Long> last = lastAccepted.computeIfAbsent(player, id -> new EnumMap<>(OperationType.class));
        Long previous = last.get(operation);
        if (previous != null && tick - previous < cooldownTicks) {
            return false;
        }
        last.put(operation, tick);
        startedThisTick++;
        return true;
    }

    public void forget(UUID player) {
        lastAccepted.remove(player);
    }
}
