package justfatlard.tp_me_plz.integration;

import justfatlard.amethyst_door.AmethystDoorBlock;
import net.minecraft.server.level.ServerPlayer;

/**
 * Into the player's geode, as through an amethyst door where they stand. Names amethyst-door's
 * types, so it is only ever reached behind the isModLoaded guard in TpMenu.
 */
public final class GeodeTrip {
	private GeodeTrip() {}

	/** Whether the player has a geode yet: one is had by going through an amethyst door. */
	public static boolean has(ServerPlayer player) {
		return justfatlard.amethyst_door.PocketVault.get(player.level().getServer()).hasPlot(player.getUUID());
	}

	public static void go(ServerPlayer player) {
		AmethystDoorBlock.visit(player);
	}
}
