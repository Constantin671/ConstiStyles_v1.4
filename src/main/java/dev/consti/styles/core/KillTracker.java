package dev.consti.styles.core;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Predicate;

/** Merkt sich, welche Ziele der Spieler zuletzt getroffen hat, und meldet deren Tod genau einmal. */
public final class KillTracker<T> {
	public static final int WINDOW_TICKS = 200;
	/** Verschwindet ein Ziel so kurz nach dem Treffer, kann das ein Kill sein. */
	public static final int VANISH_TICKS = 30;

	public enum State {
		ALIVE, DEAD, GONE
	}

	public record Status<T>(State state, T target) {
	}

	private static final class Hit<T> {
		long tick;
		T target;
	}

	private final Map<Integer, Hit<T>> hits = new HashMap<>();

	public void hit(int entityId, long tick, T target) {
		Hit<T> hit = hits.computeIfAbsent(entityId, id -> new Hit<>());
		hit.tick = tick;
		hit.target = target;
	}

	/** Der Server hat den Tod dieses Ziels direkt gemeldet. */
	public void died(int entityId, Consumer<T> onKill) {
		Hit<T> hit = hits.remove(entityId);
		if (hit != null) onKill.accept(hit.target);
	}

	/** Jemand anderes hat zuletzt Schaden verursacht. */
	public void claimedByOther(int entityId) {
		hits.remove(entityId);
	}

	public void clear() {
		hits.clear();
	}

	public void tick(long now, IntFunction<Status<T>> lookup, Predicate<T> vanishedCounts, Consumer<T> onKill) {
		Iterator<Map.Entry<Integer, Hit<T>>> it = hits.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<Integer, Hit<T>> entry = it.next();
			Hit<T> hit = entry.getValue();
			if (now - hit.tick > WINDOW_TICKS) {
				it.remove();
				continue;
			}
			Status<T> status = lookup.apply(entry.getKey());
			if (status.state() == State.ALIVE) {
				hit.target = status.target();
				continue;
			}
			it.remove();
			if (status.state() == State.DEAD) {
				onKill.accept(status.target());
			} else if (now - hit.tick <= VANISH_TICKS && vanishedCounts.test(hit.target)) {
				onKill.accept(hit.target);
			}
		}
	}
}
