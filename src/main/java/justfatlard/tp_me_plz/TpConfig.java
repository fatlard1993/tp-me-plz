package justfatlard.tp_me_plz;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import justfatlard.pandorical.api.PandoricalApi;
import net.fabricmc.loader.api.FabricLoader;

/** The file's knobs, and the same knobs on the mod's page of the mod menu for ops. */
public final class TpConfig {
	private TpConfig() {}

	private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve(Main.MOD_ID + ".properties");

	public enum Mode {
		/** Only players an op has given it to, with /tpme grant. */
		GRANTED,
		/** Every player. */
		EVERYONE
	}

	/** Whether a shortcut tile shows in a player's menu: always, never, or for the geode once they have one. */
	public enum Shown {
		ON, OFF, VISITED;

		public static Shown parse(String value, Shown fallback, boolean visited) {
			try {
				Shown shown = valueOf(value.trim().toUpperCase(java.util.Locale.ROOT));
				return shown == VISITED && !visited ? fallback : shown;
			} catch (IllegalArgumentException e) {
				return fallback;
			}
		}

		String word() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	private static Mode access = Mode.GRANTED;
	private static int maxPlaces = 9;
	private static Shown geodeButton = Shown.ON;
	private static Shown deathButton = Shown.ON;

	private static final String DEFAULT_CONFIG = """
			# TP Me Plz Configuration
			# Delete this file to regenerate with defaults.

			# Who has the teleport menu:
			#   granted  - only players an op has given it to with /tpme grant <player>. (default)
			#              Ops always have it.
			#   everyone - every player on the server.
			access=granted

			# How many places of their own each player can save, besides home and spawn.
			max_places=9

			# Whether the Geode tile shows in the menu, for players who have not chosen for themselves:
			#   on      - always; pressing it with no geode yet says to go through an amethyst door. (default)
			#   visited - only once the player has a geode, from going through an amethyst door.
			#   off     - never. /tpme geode still works.
			geode_button=on

			# Whether the Last death tile shows in the menu, for players who have not chosen for themselves:
			#   on  - whenever there is a death to go back to. (default)
			#   off - never. /tpme death still works.
			death_button=on
			""";

	public static void load() {
		try {
			if (!Files.exists(CONFIG_PATH)) {
				writeWhole(DEFAULT_CONFIG.lines().toList());
			}
			Properties props = new Properties();
			try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
				props.load(reader);
			}
			String mode = props.getProperty("access", "granted").trim().toUpperCase(java.util.Locale.ROOT);
			try {
				access = Mode.valueOf(mode);
			} catch (IllegalArgumentException e) {
				Main.LOGGER.warn("[{}] access '{}' is not granted or everyone; keeping it to granted", Main.MOD_ID, mode);
				access = Mode.GRANTED;
			}
			try {
				maxPlaces = Math.clamp(Integer.parseInt(props.getProperty("max_places", "9").trim()), 0, 30);
			} catch (NumberFormatException e) {
				Main.LOGGER.warn("[{}] max_places is not a number, using 9", Main.MOD_ID);
				maxPlaces = 9;
			}
			geodeButton = Shown.parse(props.getProperty("geode_button", "on"), Shown.ON, true);
			deathButton = Shown.parse(props.getProperty("death_button", "on"), Shown.ON, false);
		} catch (IOException e) {
			Main.LOGGER.error("[{}] Could not read config, using defaults: {}", Main.MOD_ID, e.toString());
		}
	}

	public static boolean everyone() {
		return access == Mode.EVERYONE;
	}

	/** How long a request stands: one setting for every mod's requests, on Pandorical's page of the mod menu. */
	public static int requestSeconds(net.minecraft.server.MinecraftServer server) {
		try {
			return PandoricalApi.notices().requestSeconds(server);
		} catch (LinkageError older) {
			// A Pandorical from before the shared setting: vanilla-length requests, as before it
			return 60;
		}
	}

	public static int maxPlaces() {
		return maxPlaces;
	}

	public static void setMaxPlaces(int places) {
		maxPlaces = places;
		store("max_places", String.valueOf(places));
	}

	public static Shown geodeButton() {
		return geodeButton;
	}

	public static Shown deathButton() {
		return deathButton;
	}

	public static void setAccess(Mode mode) {
		access = mode;
		store("access", mode.name().toLowerCase(java.util.Locale.ROOT));
	}

	/** One value back into the file, keeping its comments and order. */
	private static void store(String key, String value) {
		try {
			List<String> lines = Files.exists(CONFIG_PATH) ? new ArrayList<>(Files.readAllLines(CONFIG_PATH)) : new ArrayList<>();
			boolean found = false;
			for (int i = 0; i < lines.size(); i++) {
				String line = lines.get(i).trim();
				if (line.startsWith(key + "=") || line.startsWith(key + " =")) {
					lines.set(i, key + "=" + value);
					found = true;
				}
			}
			if (!found) lines.add(key + "=" + value);
			writeWhole(lines);
		} catch (IOException e) {
			Main.LOGGER.error("[{}] Could not write config: {}", Main.MOD_ID, e.toString());
		}
	}

	/**
	 * Lines into the file, written beside it and moved over it whole: opening the real file to
	 * write empties it first, and a game stopped mid-write leaves a torn file read back as defaults.
	 */
	private static void writeWhole(List<String> lines) throws IOException {
		Files.createDirectories(CONFIG_PATH.getParent());
		Path tmp = CONFIG_PATH.resolveSibling(CONFIG_PATH.getFileName() + ".tmp");
		Files.write(tmp, lines);
		try {
			Files.move(tmp, CONFIG_PATH, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException e) {
			Files.move(tmp, CONFIG_PATH, StandardCopyOption.REPLACE_EXISTING);
		}
	}

	public static void menu() {
		var group = PandoricalApi.settings().serverGroup(Main.MOD_ID, "TP Me Plz");
		Map<String, String> modes = new LinkedHashMap<>();
		modes.put("granted", "Given by command");
		modes.put("everyone", "Everyone");
		group.choice("access", "Who has it", modes, "granted")
			.describe("Given by command: only players an op gives it to with /tpme grant")
			.backedBy(player -> access.name().toLowerCase(java.util.Locale.ROOT),
				(player, value) -> {
					setAccess(Mode.valueOf(value.toUpperCase(java.util.Locale.ROOT)));
					TpMenu.refreshAll(player.level().getServer());
				});
		group.number("maxPlaces", "Places each player can save", 0, 30, 1, 9)
			.backedBy(player -> maxPlaces, (player, value) -> setMaxPlaces(value));
		if (TpMenu.GEODES) {
			group.choice("geodeDefault", "Geode tile, unless a player chooses", Shortcuts.options(true), "on")
				.describe("In the teleport menu. /tpme geode works either way")
				.backedBy(player -> geodeButton.word(), (player, value) -> {
					geodeButton = Shown.parse(value, Shown.ON, true);
					store("geode_button", geodeButton.word());
					TpMenu.refreshAll(player.level().getServer());
				});
		}
		if (TpMenu.DEAD_HEADS) {
			group.choice("deathDefault", "Last death tile, unless a player chooses", Shortcuts.options(false), "on")
				.describe("In the teleport menu. /tpme death works either way")
				.backedBy(player -> deathButton.word(), (player, value) -> {
					deathButton = Shown.parse(value, Shown.ON, false);
					store("death_button", deathButton.word());
					TpMenu.refreshAll(player.level().getServer());
				});
		}
	}
}
