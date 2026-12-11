package justfatlard.tp_me_plz.gametest;

import justfatlard.pandorical.gametest.Smoke;
import com.mojang.authlib.GameProfile;
import justfatlard.tp_me_plz.Requests;
import justfatlard.tp_me_plz.Trips;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.UUID;

/**
 * No trip lands in or leaves a sealed world (spawn-lock's lobby is one), which nothing from outside
 * crosses into or out of; with the seal off, the same trips go. The seal is a stand-in on the
 * nether, sealed and nothing else, so it is tp-me-plz's own check that is watched and not
 * Pandorical's edge for a world with its own door.
 */
public final class NoTripsAcrossTheSeal implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!Smoke.full()) return;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			TestServerConnection connection = world.getConnection();
			connection.waitForChunksRender();
			try {
				TestRealms.SEALED.set(true);
				server.runOnServer(s -> Trips.go(connection.getServerPlayer(), s.getLevel(Level.NETHER), 0.5, 70, 0.5, 0F, 0F, "In"));
				context.waitTicks(5);
				check(server.computeOnServer(s -> connection.getServerPlayer().level().dimension() == Level.OVERWORLD),
					"a trip landed in a sealed world");

				TestRealms.SEALED.set(false);
				server.runOnServer(s -> Trips.go(connection.getServerPlayer(), s.getLevel(Level.NETHER), 0.5, 70, 0.5, 0F, 0F, "In"));
				context.waitTicks(20);
				check(server.computeOnServer(s -> connection.getServerPlayer().level().dimension() == Level.NETHER),
					"a trip to a world no longer sealed did not go");

				TestRealms.SEALED.set(true);
				server.runOnServer(s -> Trips.go(connection.getServerPlayer(), s.overworld(), 0.5, 100, 0.5, 0F, 0F, "Out"));
				context.waitTicks(5);
				check(server.computeOnServer(s -> connection.getServerPlayer().level().dimension() == Level.NETHER),
					"a trip left a sealed world");
				// Nor is anybody asked from in there: the question would be a trip refused on the far side.
				check(server.computeOnServer(s -> {
					ServerPlayer me = connection.getServerPlayer();
					FakePlayer other = FakePlayer.get(s.overworld(), new GameProfile(UUID.randomUUID(), "Outside"));
					Requests.ask(me, other);
					boolean asked = Requests.asking(me, other.getUUID()) != null;
					Requests.forget(s, me.getUUID());
					return !asked;
				}), "a player in a sealed world could ask somebody to teleport");
			} finally {
				TestRealms.SEALED.set(false);
			}
			server.runOnServer(s -> Trips.go(connection.getServerPlayer(), s.overworld(), 0.5, 100, 0.5, 0F, 0F, "Back"));
			context.waitTicks(20);
		}
	}

	private static void check(boolean holds, String otherwise) {
		if (!holds) throw new AssertionError(otherwise);
	}
}
