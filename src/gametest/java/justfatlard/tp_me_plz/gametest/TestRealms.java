package justfatlard.tp_me_plz.gametest;

import justfatlard.pandorical.api.PandoricalApi;
import justfatlard.pandorical.api.RealmApi;
import justfatlard.pandorical.api.VisitApi;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.server.level.ServerPlayer;

/**
 * A stand-in at init for a world another mod holds the player's things in, as an arena or a dream
 * does, and its keeper: it holds only the players a test puts on a visit, and its way out sets them
 * down at {@link #HOME_X}, 100, 0.5 in the overworld.
 */
public final class TestRealms implements ModInitializer {
	public static final ResourceKey<Level> HELD = ResourceKey.create(Registries.DIMENSION,
		Identifier.fromNamespaceAndPath("tp-me-plz-gametest", "held_standin"));
	public static final String NAME = "the held stand-in";
	/** Who the keeper holds; nobody until a test says. */
	public static final Set<UUID> VISITING = ConcurrentHashMap.newKeySet();
	/** Whether the keeper lets anybody go: false is a pen held until a password. */
	public static final AtomicBoolean LETS_GO = new AtomicBoolean(true);
	/** How many times its way out was taken. */
	public static final AtomicInteger LEFT = new AtomicInteger();
	public static final double HOME_X = -40.5;
	/** The nether is sealed, as spawn-lock's lobby is, while this is set: sealed alone, so its edge is tp-me-plz's to keep. */
	public static final AtomicBoolean SEALED = new AtomicBoolean();

	@Override
	public void onInitialize() {
		PandoricalApi.realms().register(RealmApi.Realm.covering(Identifier.fromNamespaceAndPath("tp-me-plz-gametest", "held"),
			Component.literal(NAME), Set.of(HELD), RealmApi.Trait.HOLDS_PACK));
		PandoricalApi.realms().register(new RealmApi.Realm(Identifier.fromNamespaceAndPath("tp-me-plz-gametest", "sealed"),
			Component.literal("the sealed stand-in"), dimension -> SEALED.get() && dimension == Level.NETHER,
			EnumSet.of(RealmApi.Trait.SEALED)));
		PandoricalApi.visits().register(new VisitApi.Keeper() {
			public Identifier id() { return Identifier.fromNamespaceAndPath("tp-me-plz-gametest", "held"); }
			public boolean holds(ServerPlayer player) { return VISITING.contains(player.getUUID()); }
			public boolean mayLeave(ServerPlayer player, VisitApi.Reason why) { return LETS_GO.get(); }
			public boolean leave(ServerPlayer player, VisitApi.Reason why) {
				if (!LETS_GO.get()) return false;
				LEFT.incrementAndGet();
				VISITING.remove(player.getUUID());
				player.teleportTo(player.level().getServer().overworld(), HOME_X, 100, 0.5, Set.of(), 0F, 0F, true);
				return true;
			}
		});
	}
}
