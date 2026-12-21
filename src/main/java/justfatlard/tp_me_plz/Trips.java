package justfatlard.tp_me_plz;

import java.util.Set;
import java.util.function.Consumer;
import justfatlard.pandorical.api.PandoricalApi;
import justfatlard.pandorical.api.RealmApi;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.Vec3;

/** Moving a player, and telling them about it. */
public final class Trips {
	private Trips() {}

	/**
	 * Off whatever they are riding, across dimensions if need be, with the sound at both ends.
	 *
	 * <p>Every trip in the mod comes through here, so every trip is put down by Pandorical's landing
	 * rather than at the asked-for numbers: near where they meant, on a floor, and not inside
	 * whoever is already standing there.
	 */
	public static boolean go(ServerPlayer player, ServerLevel level, double x, double y, double z,
			float yaw, float pitch, String arrived) {
		return go(player, level, x, y, z, yaw, pitch, arrived, null);
	}

	/**
	 * How a trip is made again once the player has left the held world it would have taken them out
	 * of: who wanted them moved (null for their own trip), where to, in the words the dialog reads
	 * them in ("Leave the arena to go to Mine?"), and the whole trip from the top, which checks
	 * everything again with the player as they are once out.
	 */
	public record Again(Component asker, Component destination, Consumer<ServerPlayer> trip) {
		public static Again own(String destination, Consumer<ServerPlayer> trip) {
			return new Again(null, Component.literal(destination), trip);
		}
	}

	/**
	 * As {@link #go(ServerPlayer, ServerLevel, double, double, double, float, float, String)}, but out
	 * of a held world the player is asked whether to leave it first, and {@code again} is made once
	 * they are out. True only where they were moved now.
	 */
	public static boolean go(ServerPlayer player, ServerLevel level, double x, double y, double z,
			float yaw, float pitch, String arrived, Again again) {
		if (inHeldWorld(player)) {
			// Into another held world, or about inside this one, leaving would be for nothing: it is
			// refused on the far side all the same.
			if (again == null || held(PandoricalApi.realms().of(level.dimension())) || !offerOut(player, again)) refuseOut(player);
			return false;
		}
		Component in = refusalIn(player, level);
		if (in != null) {
			say(player, in);
			return false;
		}
		justfatlard.pandorical.api.LandingApi.Spot spot = PandoricalApi.landing().near(player, level, x, y, z);
		Vec3 at = spot.at();
		// Any other edge Pandorical keeps, asked first so the trip is refused with its reason rather than failing silently.
		Component edge = PandoricalApi.visits().teleportRefusal(player, level, at);
		if (edge != null) {
			say(player, edge);
			return false;
		}
		ServerLevel from = player.level();
		from.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_TELEPORT,
			SoundSource.PLAYERS, 0.6F, 1.0F);
		player.stopRiding();
		player.teleportTo(level, at.x, at.y, at.z, Set.<Relative>of(), yaw, pitch, true);
		player.resetFallDistance();
		level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 0.6F, 1.2F);
		// Said rather than swallowed: the trip happened, but not onto anything that holds, and
		// somebody dropped into lava deserves to know it was not a near miss.
		if (!spot.found()) say(player, "Nothing safe to stand on there: mind your step");
		else if (arrived != null) say(player, arrived);
		return true;
	}

	/**
	 * For a trip out of a held world that does not come through {@link #go} (the last death, made by
	 * Dead Heads): asks whether to leave first, and refuses where it cannot.
	 */
	public static void leaveFirst(ServerPlayer player, Again again) {
		if (!offerOut(player, again)) refuseOut(player);
	}

	/**
	 * Asks the player whether to leave the held world they stand in for this trip, on the dialog
	 * Pandorical draws; false where nothing holds them there or what does will not let them go.
	 */
	private static boolean offerOut(ServerPlayer player, Again again) {
		return PandoricalApi.visits().offerLeave(player, again.asker(), again.destination(), now -> {
			// Wherever the world's own way out set them down: if that is held too, no further.
			if (inHeldWorld(now)) refuseOut(now);
			else if (!Access.allowed(now)) TpMenu.refuse(now);
			else again.trip().accept(now);
		});
	}

	/**
	 * Whether this player stands in a world whose own door is the only way out of it: one that holds
	 * their things aside (a PvP Dimensions arena, the Learning Blocks classroom, Minicraft's workshop
	 * or a dream), keeps its edge shut, or is sealed to everything from outside (spawn-lock's lobby),
	 * as the mod it belongs to tells Pandorical. A trip would walk past that door, where what they
	 * carry is handed back.
	 */
	public static boolean inHeldWorld(ServerPlayer player) {
		return held(PandoricalApi.realms().of(player.level().dimension()));
	}

	private static boolean held(RealmApi.Realm realm) {
		return realm != null && (realm.has(RealmApi.Trait.HOLDS_PACK) || realm.has(RealmApi.Trait.DOORS_ONLY)
			|| realm.has(RealmApi.Trait.SEALED));
	}

	/** Why no trip leaves from where this player stands, naming the world; null where trips may. */
	public static Component refusalOut(ServerPlayer player) {
		RealmApi.Realm here = PandoricalApi.realms().of(player.level().dimension());
		if (!held(here)) return null;
		return Component.empty().append("No teleporting out of ").append(here.name()).append(": leave it its own way first");
	}

	/** Refuse a trip out of a held world, saying why: where it is not offered, or cannot be. */
	public static void refuseOut(ServerPlayer player) {
		Component why = refusalOut(player);
		if (why != null) say(player, why);
	}

	/** Why no trip lands in this world from where the player is, naming it; null where it may. */
	private static Component refusalIn(ServerPlayer player, ServerLevel level) {
		RealmApi.Realm there = PandoricalApi.realms().of(level.dimension());
		if (!held(there) || there == PandoricalApi.realms().of(player.level().dimension())) return null;
		return Component.empty().append("No teleporting into ").append(there.name()).append(": it has its own way in");
	}

	/** To the world's spawn, wherever the world keeps it. */
	public static void spawn(ServerPlayer player) {
		ServerLevel overworld = player.level().getServer().overworld();
		LevelData.RespawnData respawn = overworld.getRespawnData();
		ServerLevel level = player.level().getServer().getLevel(respawn.dimension());
		if (level == null) level = overworld;
		BlockPos pos = respawn.pos();
		go(player, level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, respawn.yaw(), respawn.pitch(), "Spawn",
			Again.own("spawn", Trips::spawn));
	}

	/** On the action bar: a trip is its own confirmation, and chat is for the conversation. */
	public static void say(ServerPlayer player, String what) {
		say(player, Component.literal(what));
	}

	public static void say(ServerPlayer player, Component what) {
		player.sendSystemMessage(what.copy().withStyle(ChatFormatting.LIGHT_PURPLE), true);
	}
}
