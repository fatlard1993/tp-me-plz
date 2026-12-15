package justfatlard.tp_me_plz.gametest;

import justfatlard.tp_me_plz.Access;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;

/**
 * In a world of their own, the player may teleport without being given it. A world opened without
 * cheats makes its owner no op, and nobody else is there to run /tpme grant. The test world's player
 * is its owner and not an op, the very case.
 */
public final class OwnWorldTeleports implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerConnection connection = world.getConnection();
			connection.waitForChunksRender();
			String state = world.getServer().computeOnServer(server -> {
				ServerPlayer player = connection.getServerPlayer();
				return "owner=" + server.isSingleplayerOwner(player.nameAndId())
					+ " granted=" + Access.granted(player) + " allowed=" + Access.allowed(player);
			});
			if (!state.equals("owner=true granted=false allowed=true")) {
				throw new AssertionError("the owner of a world of their own, never given teleporting, is not let teleport: " + state);
			}
			System.out.println("[tp-me-plz-test] own world teleports passed");
		}
	}
}
