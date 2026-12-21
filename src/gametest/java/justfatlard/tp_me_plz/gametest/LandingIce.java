package justfatlard.tp_me_plz.gametest;

import justfatlard.pandorical.api.LandingApi;
import justfatlard.pandorical.api.PandoricalApi;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * A trip is not put down on ice that cracks away: a spot asked for on brittle ice (or frost-walker
 * ice) is passed over for the solid ground beside it, the README's "ground that holds you".
 */
public final class LandingIce implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			TestServerConnection connection = world.getConnection();
			connection.waitForChunksRender();
			for (Block ice : new Block[] {Blocks.BRITTLE_ICE, Blocks.FROSTED_ICE}) {
				String landed = server.computeOnServer(s -> {
					ServerLevel level = s.overworld();
					ServerPlayer player = connection.getServerPlayer();
					// Up in the open air beside the player, so the two blocks are the only floors in reach.
					BlockPos onIce = player.blockPosition().offset(2, 30, 0);
					BlockPos onStone = onIce.offset(2, 0, 0);
					level.setBlockAndUpdate(onIce, ice.defaultBlockState());
					level.setBlockAndUpdate(onStone, Blocks.STONE.defaultBlockState());
					LandingApi.Spot spot = PandoricalApi.landing().near(player, level, onIce.getX() + 0.5, onIce.getY() + 1, onIce.getZ() + 0.5);
					level.setBlockAndUpdate(onIce, Blocks.AIR.defaultBlockState());
					level.setBlockAndUpdate(onStone, Blocks.AIR.defaultBlockState());
					BlockPos floor = BlockPos.containing(spot.at().x, spot.at().y - 0.1, spot.at().z);
					if (!spot.found()) return "nowhere";
					return floor.equals(onStone) ? "stone" : floor.equals(onIce) ? "ice" : "elsewhere " + floor;
				});
				if (!landed.equals("stone")) {
					throw new AssertionError("a trip asked onto " + ice + " landed on " + landed + ", not the stone beside it");
				}
			}
			System.out.println("[tp-me-plz-test] landing on ice passed");
		}
	}
}
