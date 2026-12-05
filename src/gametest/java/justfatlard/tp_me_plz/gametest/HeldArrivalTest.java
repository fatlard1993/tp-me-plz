package justfatlard.tp_me_plz.gametest;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import justfatlard.pandorical.api.PandoricalApi;
import justfatlard.tp_me_plz.Places;
import justfatlard.tp_me_plz.Reclaims;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.server.permissions.Permissions;

/**
 * A player arriving while something holds them at the door (a password pen) is not given their
 * places back, with its line on the action bar, until nothing holds them; one arriving free is
 * given them at once.
 */
public final class HeldArrivalTest implements FabricClientGameTest {
	/** Only the test's own maker, and only while the test says so: the test outlives this world. */
	private static volatile UUID held = null;

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!"full".equals(System.getProperty("pandorical.test.level", "smoke"))) return;
		PandoricalApi.heldWhile(player -> player.getUUID().equals(held));

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runOnServer(s -> {
				var host = world.getConnection().getServerPlayer();
				if (!host.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
					System.out.println("[tp-me-plz-test] the host is not an op here, so a place cannot be made private for its maker");
					return;
				}
				FakePlayer maker = FakePlayer.get(s.overworld(), new GameProfile(UUID.randomUUID(), "Penned"));
				FakePlayer stranger = FakePlayer.get(s.overworld(), new GameProfile(UUID.randomUUID(), "Stranger"));
				Places.add(maker, new Places.Spot(s.overworld().dimension(), 0.5, 100, 0.5, 0F, 0F), "minecraft:oak_door", "Den");
				Places.toggleShared(maker, 0);
				// Made private by an op while the maker is away: it waits to be given back.
				Places.changeShared(host, Places.sharedNamed(stranger, "Den"), false);
				check(Places.of(maker).isEmpty(), "the place was given back before its maker arrived");

				held = maker.getUUID();
				try {
					Reclaims.arrived(maker);
					check(Places.of(maker).isEmpty(), "a held arrival was given their places back, and told so over the pen");
				} finally {
					held = null;
				}
				Reclaims.arrived(maker);
				check(Places.of(maker).size() == 1, "a free arrival was not given their places back");
			});
		} finally {
			held = null;
		}
		context.waitTicks(10);
	}

	private static void check(boolean holds, String otherwise) {
		if (!holds) throw new AssertionError(otherwise);
	}
}
