package justfatlard.tp_me_plz;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import justfatlard.pandorical.api.PandoricalApi;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Places an op made private while their maker was away, given back as the maker arrives, once
 * nothing is holding them at the door.
 *
 * <p>Giving them back says so on the action bar. A player still held short of play - kept in a
 * password pen until they answer - has one instruction to read, and a line about their places over
 * it is noise at best. So a held arrival waits here and is served the moment nothing says it is
 * held any longer: the same line a few seconds late, as Pandorical's own arrivals wait.
 */
public final class Reclaims {
	private Reclaims() {}

	/** Joined while held, still to be given their places back. */
	private static final Set<UUID> waiting = ConcurrentHashMap.newKeySet();

	/** Once a second is soon enough for somebody being asked a password. */
	private static final int EVERY = 20;

	/** Somebody joined: given back now, or when whatever is holding them lets go. */
	public static void arrived(ServerPlayer player) {
		if (PandoricalApi.isHeld(player)) {
			waiting.add(player.getUUID());
			return;
		}
		Places.reclaim(player);
	}

	static void tick(MinecraftServer server) {
		if (waiting.isEmpty() || server.getTickCount() % EVERY != 0) return;
		boolean served = false;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!waiting.contains(player.getUUID()) || PandoricalApi.isHeld(player)) continue;
			waiting.remove(player.getUUID());
			Places.reclaim(player);
			served = true;
		}
		if (served) TpMenu.refreshAll(server);
	}

	/** Left before being let in; the next visit asks again. */
	static void forget(UUID player) {
		waiting.remove(player);
	}

	/** Each world on a fresh server in the same JVM starts with nobody waiting. */
	static void clear() {
		waiting.clear();
	}
}
