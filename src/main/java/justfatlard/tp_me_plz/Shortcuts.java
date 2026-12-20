package justfatlard.tp_me_plz;

import java.util.LinkedHashMap;
import java.util.Map;
import justfatlard.pandorical.api.PandoricalApi;
import justfatlard.pandorical.api.SettingsApi;
import net.minecraft.server.level.ServerPlayer;

/**
 * Whether the Geode and Last death tiles show in a player's menu. Each player chooses for
 * themselves, or leaves it to the server's default. Only the tile: the trip itself, by command or
 * action menu, is there whatever is chosen.
 */
public final class Shortcuts {
	private Shortcuts() {}

	private static final String SERVER = "server";

	private static SettingsApi.Setting<String> geode;
	private static SettingsApi.Setting<String> death;

	/** The server's choices; a player's own have "as the server has it" in front. */
	static Map<String, String> options(boolean visited) {
		Map<String, String> options = new LinkedHashMap<>();
		options.put("on", "Shown");
		if (visited) options.put("visited", "Once you have a geode");
		options.put("off", "Hidden");
		return options;
	}

	private static Map<String, String> own(boolean visited) {
		Map<String, String> options = new LinkedHashMap<>();
		options.put(SERVER, "As the server has it");
		options.putAll(options(visited));
		return options;
	}

	static void register() {
		var group = PandoricalApi.settings().group(Main.MOD_ID, "TP Me Plz");
		if (TpMenu.GEODES) {
			geode = group.choice("geodeButton", "Geode tile", own(true), SERVER)
				.describe("In your teleport menu. /tpme geode works either way")
				.onChange((player, value) -> TpMenu.refresh(player));
		}
		if (TpMenu.DEAD_HEADS) {
			death = group.choice("deathButton", "Last death tile", own(false), SERVER)
				.describe("In your teleport menu. /tpme death works either way")
				.onChange((player, value) -> TpMenu.refresh(player));
		}
	}

	static boolean geode(ServerPlayer player) {
		if (!TpMenu.GEODES) return false;
		TpConfig.Shown shown = chosen(geode.get(player), TpConfig.geodeButton(), true);
		// Asked only when it matters: whether there is a geode is a look into amethyst-door's records.
		return shown == TpConfig.Shown.VISITED ? justfatlard.tp_me_plz.integration.GeodeTrip.has(player) : shows(shown, false);
	}

	static boolean death(ServerPlayer player) {
		if (!TpMenu.DEAD_HEADS) return false;
		// "On" is still only when there is a death to go back to, as it always was.
		return shows(chosen(death.get(player), TpConfig.deathButton(), false), false)
			&& justfatlard.tp_me_plz.integration.DeathTrip.has(player);
	}

	/**
	 * What one player gets: their own choice, or the server's where they left it to the server. A
	 * choice that does not apply here (visited, for a tile that has no such state) is the server's too.
	 */
	public static TpConfig.Shown chosen(String own, TpConfig.Shown server, boolean visited) {
		return own == null || own.equals(SERVER) ? server : TpConfig.Shown.parse(own, server, visited);
	}

	/** Whether the tile shows, given whether the player has what "visited" waits for. */
	public static boolean shows(TpConfig.Shown shown, boolean had) {
		return switch (shown) {
			case ON -> true;
			case OFF -> false;
			case VISITED -> had;
		};
	}
}
