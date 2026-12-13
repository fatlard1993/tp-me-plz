package justfatlard.tp_me_plz.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import justfatlard.pandorical.api.PandoricalApi;
import justfatlard.pandorical.gametest.Smoke;
import justfatlard.tp_me_plz.Requests;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;

/**
 * Two players asking the same one at once, with real players on the server's list (an answer looks
 * its asker up there, so a fake player off the list would only ever be "not on any more").
 *
 * <p>Each ask is keyed by its asker, so two asks waiting on one player are two questions: answering
 * one leaves the other standing, and an asker who has since asked somebody else is no longer
 * answered by the first. Somebody held at the gate is never asked, and an ask that was standing
 * when its asker came to be held moves nobody out of the pen when it is said yes to.
 */
public final class AsksAtOnce implements FabricClientGameTest {
	/** Who the test holds at the gate, and only while it says so: the hold outlives this world. */
	private static volatile UUID held = null;
	private static boolean registered = false;

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!registered) {
			PandoricalApi.heldWhile(player -> player.getUUID().equals(held));
			registered = true;
		}
		List<String> failed = new ArrayList<>();
		try {
			Smoke.run(context, "tp-me-plz", session -> session.onServer(s -> {
				ServerPlayer host = session.player();
				ServerPlayer ann = join(s, "Ann");
				ServerPlayer cal = join(s, "Cal");
				try {
					both(s, host, ann, cal, failed);
					gate(s, host, ann, cal, failed);
				} finally {
					held = null;
					leave(ann);
					leave(cal);
				}
			}));
		} finally {
			held = null;
		}
		if (!failed.isEmpty()) throw new AssertionError(String.join("; ", failed));
		System.out.println("[tp-me-plz-test] asks at once passed");
	}

	/** Ann and Cal both ask to come to the host; the host answers each, and Ann changes her mind. */
	private static void both(MinecraftServer s, ServerPlayer host, ServerPlayer ann, ServerPlayer cal, List<String> failed) {
		apart(host, ann, cal);
		Requests.ask(ann, host);
		Requests.ask(cal, host);
		check(failed, Requests.askingOf(host).size() == 2, "two asks at once: the host is not waiting on both");

		Requests.accept(host, ann);
		check(failed, near(ann, host), "two asks at once: the one said yes to did not bring Ann over");
		check(failed, !near(cal, host), "two asks at once: saying yes to Ann brought Cal over too");
		check(failed, Requests.asking(cal, host.getUUID()) == Requests.Way.THERE,
			"two asks at once: answering Ann's ask took Cal's away");

		Requests.deny(host, cal);
		check(failed, !near(cal, host), "two asks at once: saying no to Cal moved him");
		check(failed, Requests.askingOf(host).isEmpty(), "two asks at once: an ask is still waiting after both were answered");

		// Ann asks the host, then asks Cal instead before the host answers: the first is taken back.
		apart(host, ann, cal);
		Requests.ask(ann, host);
		Requests.ask(ann, cal);
		Requests.accept(host, ann);
		check(failed, !near(ann, host), "asking someone else: the host's late yes still brought Ann over");
		check(failed, Requests.asking(ann, cal.getUUID()) == Requests.Way.THERE,
			"asking someone else: the host's late yes took Ann's ask of Cal away");
		Requests.forget(s, ann.getUUID());
	}

	/** Ann at the gate while Cal is free: Cal's ask stands and Ann's never does, either way. */
	private static void gate(MinecraftServer s, ServerPlayer host, ServerPlayer ann, ServerPlayer cal, List<String> failed) {
		apart(host, ann, cal);
		held = ann.getUUID();
		Requests.ask(cal, host);
		Requests.ask(ann, host);
		check(failed, Requests.asking(ann, host.getUUID()) == null, "at the gate: Ann could ask from the pen");
		check(failed, Requests.asking(cal, host.getUUID()) == Requests.Way.THERE,
			"at the gate: refusing Ann took away Cal's ask, standing beside it");
		Requests.forget(s, cal.getUUID());

		Requests.ask(cal, ann);
		Requests.bring(cal, ann);
		check(failed, Requests.asking(cal, ann.getUUID()) == null, "at the gate: Cal could ask Ann while she was in the pen");

		// Ann asks while free, and is held before the host answers: the yes moves nobody.
		held = null;
		apart(host, ann, cal);
		Requests.ask(ann, host);
		Requests.ask(cal, host);
		held = ann.getUUID();
		check(failed, Requests.askingOf(host).size() == 1,
			"at the gate: Ann's standing ask is still listed for the host while she is in the pen");
		Requests.accept(host, ann);
		check(failed, !near(ann, host), "at the gate: saying yes to Ann's standing ask took her out of the pen");
		Requests.accept(host, cal);
		check(failed, near(cal, host), "at the gate: Cal's ask, standing beside Ann's, did not bring him over");
		held = null;
		Requests.forget(s, ann.getUUID());
		Requests.forget(s, cal.getUUID());
	}

	/** The three well apart in the host's world, so a trip is plain to see. */
	private static void apart(ServerPlayer host, ServerPlayer ann, ServerPlayer cal) {
		ann.teleportTo(host.level(), host.getX() + 24, host.getY(), host.getZ(), Set.of(), 0F, 0F, true);
		cal.teleportTo(host.level(), host.getX() - 24, host.getY(), host.getZ(), Set.of(), 0F, 0F, true);
	}

	private static boolean near(ServerPlayer one, ServerPlayer other) {
		return one.level() == other.level() && one.distanceTo(other) < 6;
	}

	/** A player joined to the server's list as a connection would be, as Pandorical's ServerSmoke does. */
	private static ServerPlayer join(MinecraftServer server, String name) {
		GameProfile profile = new GameProfile(UUID.randomUUID(), name);
		ServerPlayer player = new ServerPlayer(server, server.overworld(), profile, ClientInformation.createDefault());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, CommonListenerCookie.createInitial(profile, false));
		return player;
	}

	private static void leave(ServerPlayer player) {
		if (player.level().getServer().getPlayerList().getPlayer(player.getUUID()) == null) return;
		player.connection.onDisconnect(new DisconnectionDetails(Component.literal("the test is over")));
	}

	private static void check(List<String> failed, boolean holds, String otherwise) {
		if (!holds) failed.add(otherwise);
	}
}
