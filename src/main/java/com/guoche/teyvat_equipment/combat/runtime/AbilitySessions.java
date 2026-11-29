package com.guoche.teyvat_equipment.combat.runtime;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/** Transient server state for abilities whose sessions belong to one player in one level. */
public final class AbilitySessions<T extends AbilitySessions.Session> {
    public interface Session {
        default void discard() {
        }
    }

    private final Map<ServerLevel, Map<UUID, T>> levels = new IdentityHashMap<>();
    private final Supplier<T> factory;

    public AbilitySessions(Supplier<T> factory) {
        this.factory = factory;
    }

    public T getOrCreate(ServerPlayer player) {
        return levels.computeIfAbsent(player.serverLevel(), ignored -> new HashMap<>())
                .computeIfAbsent(player.getUUID(), ignored -> factory.get());
    }

    public @Nullable T get(ServerPlayer player) {
        var sessions = levels.get(player.serverLevel());
        return sessions == null ? null : sessions.get(player.getUUID());
    }

    public void tick(ServerLevel level, BiPredicate<ServerPlayer, T> finished) {
        var sessions = levels.get(level);
        if (sessions == null) return;
        // Damage during a session tick can synchronously remove another owner's session.
        for (var entry : List.copyOf(sessions.entrySet())) {
            var owner = entry.getKey();
            var session = entry.getValue();
            if (sessions.get(owner) != session) continue;
            if (!(level.getPlayerByUUID(owner) instanceof ServerPlayer player) || player.level() != level
                    || !player.isAlive() || player.isRemoved() || player.isSpectator()
                    || finished.test(player, session)) {
                remove(level, sessions, owner, session);
            }
        }
    }

    public void ownerLeft(UUID owner) {
        for (var level : List.copyOf(levels.keySet())) {
            var sessions = levels.get(level);
            if (sessions == null) continue;
            var session = sessions.get(owner);
            if (session != null) remove(level, sessions, owner, session);
        }
    }

    public void unload(ServerLevel level) {
        var sessions = levels.remove(level);
        if (sessions == null) return;
        var discarded = List.copyOf(sessions.values());
        sessions.clear();
        discarded.forEach(Session::discard);
    }

    private void remove(ServerLevel level, Map<UUID, T> sessions, UUID owner, T expected) {
        if (sessions.get(owner) != expected) return;
        sessions.remove(owner);
        if (sessions.isEmpty() && levels.get(level) == sessions) levels.remove(level);
        expected.discard();
    }
}
