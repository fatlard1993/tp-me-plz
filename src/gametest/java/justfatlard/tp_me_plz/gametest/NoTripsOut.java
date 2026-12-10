package justfatlard.tp_me_plz.gametest;

import justfatlard.tp_me_plz.Trips;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * No trip leaves a world whose mod holds the player's things aside, whichever mod that is: the
 * world is known by what it told Pandorical, not by its namespace. The refusal names the world.
 */
public final class NoTripsOut implements FabricClientGameTest {
	/** What the action bar said, as the client got it. */
	private static final List<String> told = new CopyOnWriteArrayList<>();

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			TestServerConnection connection = world.getConnection();
			connection.waitForChunksRender();
			ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
				if (overlay) told.add(message.getString());
			});
			server.runOnServer(s -> {
				ServerLevel held = s.getLevel(TestRealms.HELD);
				check(held != null, "the held stand-in world is not loaded");
				connection.getServerPlayer().teleportTo(held, 0.5, held.getMinY() + 4, 0.5, Set.of(), 0F, 0F, true);
			});
			context.waitTicks(5);
			server.runOnServer(s -> {
				ServerPlayer player = connection.getServerPlayer();
				check(player.level().dimension().equals(TestRealms.HELD), "could not stand in the held world to try");
				Trips.spawn(player);
				check(player.level().dimension().equals(TestRealms.HELD), "a trip took the player out of a held world");
				// Back out by the world's own door (here, a plain teleport: the stand-in keeps no edge).
				player.teleportTo(s.overworld(), 0.5, 100, 0.5, Set.of(), 0F, 0F, true);
			});
			context.waitTicks(5);
			String said = String.join(" | ", told);
			check(said.contains("No teleporting out of " + TestRealms.NAME), "the refusal on the action bar does not name the world: " + said);
			server.runOnServer(s -> {
				ServerPlayer player = connection.getServerPlayer();
				ServerLevel held = s.getLevel(TestRealms.HELD);
				Trips.go(player, held, 0.5, held.getMinY() + 4, 0.5, 0F, 0F, "In");
				check(!player.level().dimension().equals(TestRealms.HELD), "a trip landed in a held world");
			});
			System.out.println("[tp-me-plz-test] no trips out passed");
		}
	}

	private static void check(boolean holds, String otherwise) {
		if (!holds) throw new AssertionError(otherwise);
	}
}
