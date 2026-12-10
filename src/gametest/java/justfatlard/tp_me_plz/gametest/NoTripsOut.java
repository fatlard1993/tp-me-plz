package justfatlard.tp_me_plz.gametest;

import justfatlard.pandorical.realm.LeaveOffers;
import justfatlard.tp_me_plz.Access;
import justfatlard.tp_me_plz.Places;
import justfatlard.tp_me_plz.Trips;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.server.dialog.ConfirmationDialog;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A trip out of a world whose mod holds the player's things aside asks whether to leave it, on
 * Pandorical's dialog, and goes on to where it was going once the world's own way out has let them
 * go. Where nothing there holds them, or what does will not let them go, it is refused as before,
 * naming the world. The world is known by what it told Pandorical, not by its namespace.
 */
public final class NoTripsOut implements FabricClientGameTest {
	/** What the action bar said, as the client got it. */
	private static final List<String> told = new CopyOnWriteArrayList<>();
	private static final double PLACE_X = 60.5;

	@Override
	public void runTest(ClientGameTestContext context) {
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (overlay) told.add(message.getString());
		});
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			TestServerConnection connection = world.getConnection();
			connection.waitForChunksRender();
			server.runOnServer(s -> {
				ServerLevel held = s.getLevel(TestRealms.HELD);
				check(held != null, "the held stand-in world is not loaded");
				ServerPlayer player = connection.getServerPlayer();
				Access.set(player, true);
				Places.add(player, new Places.Spot(s.overworld().dimension(), PLACE_X, 100, 0.5, 0F, 0F), "minecraft:spyglass", "Lookout");
				player.teleportTo(held, 0.5, held.getMinY() + 4, 0.5, Set.of(), 0F, 0F, true);
			});
			context.waitTicks(5);

			// Nobody holds them there: refused, naming the world.
			told.clear();
			server.runOnServer(s -> {
				ServerPlayer player = connection.getServerPlayer();
				check(player.level().dimension().equals(TestRealms.HELD), "could not stand in the held world to try");
				Trips.spawn(player);
				check(player.level().dimension().equals(TestRealms.HELD), "a trip took the player out of a held world");
				check(LeaveOffers.pending(player) == null, "offered to leave a world nothing holds them in");
			});
			context.waitTicks(5);
			String said = String.join(" | ", told);
			check(said.contains("No teleporting out of " + TestRealms.NAME), "the refusal on the action bar does not name the world: " + said);

			// Held by a keeper that will not let them go: the same refusal, no choice that would fail.
			told.clear();
			server.runOnServer(s -> {
				ServerPlayer player = connection.getServerPlayer();
				TestRealms.VISITING.add(player.getUUID());
				TestRealms.LETS_GO.set(false);
				TestRealms.LEFT.set(0);
				s.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "tpme place Lookout");
				check(player.level().dimension().equals(TestRealms.HELD), "a trip took the player out past a keeper that holds them");
				check(LeaveOffers.pending(player) == null, "offered to leave past a keeper that will not let them go");
			});
			context.waitTicks(5);
			said = String.join(" | ", told);
			check(said.contains("No teleporting out of " + TestRealms.NAME), "a keeper that will not let go did not get the old refusal: " + said);

			// Held by a keeper that lets them go: asked, and once out, on to the place.
			server.runOnServer(s -> {
				ServerPlayer player = connection.getServerPlayer();
				TestRealms.LETS_GO.set(true);
				s.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "tpme place Lookout");
				check(player.level().dimension().equals(TestRealms.HELD), "a trip out went without asking");
				check(LeaveOffers.pending(player) != null, "a trip out of a held world was refused instead of offering to leave it");
			});
			String body = dialogBody(context);
			check(body.startsWith("Leave " + TestRealms.NAME + " to go to Lookout?"), "the offer reads: " + body);
			press(context, "Leave and go");
			server.runOnServer(s -> {
				ServerPlayer player = connection.getServerPlayer();
				check(TestRealms.LEFT.get() == 1, "the world's own way out was not taken: " + TestRealms.LEFT.get());
				check(player.level().dimension().equals(s.overworld().dimension()) && Math.abs(player.getX() - PLACE_X) < 4,
					"not at the place once out, but " + player.level().dimension().identifier() + " " + player.position());
			});

			// Back out, and no trip lands in it.
			server.runOnServer(s -> {
				ServerPlayer player = connection.getServerPlayer();
				ServerLevel held = s.getLevel(TestRealms.HELD);
				Trips.go(player, held, 0.5, held.getMinY() + 4, 0.5, 0F, 0F, "In");
				check(!player.level().dimension().equals(TestRealms.HELD), "a trip landed in a held world");
			});
			System.out.println("[tp-me-plz-test] no trips out passed");
		} finally {
			TestRealms.VISITING.clear();
			TestRealms.LETS_GO.set(true);
		}
	}

	/** The text of the dialog the client is showing: what the player reads. */
	private static String dialogBody(ClientGameTestContext context) {
		context.waitTicks(5);
		return context.computeOnClient(client -> {
			Screen screen = client.gui.screen();
			if (!(screen instanceof DialogScreen<?> dialogScreen)) throw new AssertionError("no dialog on the client, but " + screen);
			try {
				Field field = DialogScreen.class.getDeclaredField("dialog");
				field.setAccessible(true);
				if (!(field.get(dialogScreen) instanceof ConfirmationDialog dialog)) throw new AssertionError("not a confirmation");
				return ((PlainMessage) dialog.common().body().getFirst()).contents().getString();
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
		});
	}

	/** Presses the dialog's button as the player would, and lets the answer reach the server. */
	private static void press(ClientGameTestContext context, String label) {
		context.runOnClient(client -> {
			Screen screen = client.gui.screen();
			if (!(screen instanceof DialogScreen<?>)) throw new AssertionError("no dialog to answer, but " + screen);
			for (GuiEventListener child : screen.children()) {
				if (child instanceof AbstractButton button && button.getMessage().getString().equals(label)) {
					button.onPress(new KeyEvent(257, 0, 0, false));
					return;
				}
			}
			throw new AssertionError("no " + label + " button on the dialog");
		});
		context.waitTicks(10);
	}

	private static void check(boolean holds, String otherwise) {
		if (!holds) throw new AssertionError(otherwise);
	}
}
