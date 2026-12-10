package justfatlard.tp_me_plz.gametest;

import justfatlard.pandorical.api.PandoricalApi;
import justfatlard.pandorical.api.RealmApi;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.Set;

/** A stand-in at init for a world another mod holds the player's things in, as an arena or a dream does. */
public final class TestRealms implements ModInitializer {
	public static final ResourceKey<Level> HELD = ResourceKey.create(Registries.DIMENSION,
		Identifier.fromNamespaceAndPath("tp-me-plz-gametest", "held_standin"));
	public static final String NAME = "the held stand-in";

	@Override
	public void onInitialize() {
		PandoricalApi.realms().register(RealmApi.Realm.covering(Identifier.fromNamespaceAndPath("tp-me-plz-gametest", "held"),
			Component.literal(NAME), Set.of(HELD), RealmApi.Trait.HOLDS_PACK));
	}
}
