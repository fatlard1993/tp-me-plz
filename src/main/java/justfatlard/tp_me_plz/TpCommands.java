package justfatlard.tp_me_plz;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.arguments.StringArgument;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Collection;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import net.minecraft.commands.CommandPermissionLevels;
/**
 * {@code /tpme}: the menu, and each of its buttons as a word, for a player without the key bound
 * or without Pandorical at all. {@code accept} and {@code deny} are anybody's, since the answer
 * belongs to whoever was asked; {@code grant} and {@code revoke} are for ops.
 */
public final class TpCommands {
	private TpCommands() {}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("tpme")
			.executes(context -> run(context, TpMenu::openFor))
			.then(Commands.literal("home").executes(context -> run(context, Places::home)))
			.then(Commands.literal("place")
				.then(Commands.argument("name", StringArgument.greedyString())
					.executes(context -> run(context, player -> {
						String name = StringArgument.getString(context, "name");
						int index = Places.indexOf(player, name);
						SharedPlaces.Shared shared = index < 0 ? Places.sharedNamed(player, name) : null;
						if (index >= 0) Places.go(player, index);
						else if (shared != null) Places.goShared(player, shared);
						else Trips.say(player, "No place by that name, yours or shared");
					}))))
			// For a player without the menu: saved here, pictured by what is in their hand.
			.then(Commands.literal("newplace")
				.executes(context -> stay(context, player -> newPlace(player, "")))
				.then(Commands.argument("name", StringArgument.greedyString())
					.executes(context -> stay(context, player -> newPlace(player, StringArgument.getString(context, "name"))))))
			.then(Commands.literal("delplace")
				.then(Commands.argument("name", StringArgument.greedyString())
					.executes(context -> stay(context, player -> {
						String name = StringArgument.getString(context, "name");
						int index = Places.indexOf(player, name);
						SharedPlaces.Shared shared = index < 0 ? Places.sharedNamed(player, name) : null;
						if (index >= 0) Places.delete(player, index);
						// Someone else's shared place, which only an op may delete; changeShared says so otherwise
						else if (shared != null) Places.changeShared(player, shared, true);
						else Trips.say(player, "You have no place by that name");
						TpMenu.refreshAll(player.level().getServer());
					}))))
			.then(Commands.literal("picture")
				.then(Commands.argument("name", StringArgument.greedyString())
					.executes(context -> stay(context, player -> {
						Places.Place place = mine(player, StringArgument.getString(context, "name"));
						if (place == null) return;
						if (player.getMainHandItem().isEmpty()) Trips.say(player, "Hold what should picture it");
						else Places.change(player, place, Picture.of(player.getMainHandItem(), player.registryAccess()), null);
						TpMenu.refreshAll(player.level().getServer());
					}))))
			.then(Commands.literal("rename")
				.then(Commands.argument("name", StringArgument.string())
					.then(Commands.argument("to", StringArgument.greedyString())
						.executes(context -> stay(context, player -> {
							Places.Place place = mine(player, StringArgument.getString(context, "name"));
							if (place == null) return;
							Places.change(player, place, null, StringArgument.getString(context, "to"));
							TpMenu.refreshAll(player.level().getServer());
						})))))
			.then(Commands.literal("share")
				.then(Commands.argument("name", StringArgument.greedyString())
					.executes(context -> stay(context, player -> setShared(player, StringArgument.getString(context, "name"), true)))))
			.then(Commands.literal("unshare")
				.then(Commands.argument("name", StringArgument.greedyString())
					.executes(context -> stay(context, player -> setShared(player, StringArgument.getString(context, "name"), false)))))
			.then(Commands.literal("spawn").executes(context -> run(context, Trips::spawn)))
			.then(Commands.literal("death").executes(context -> run(context, TpMenu::lastDeath)))
			.then(Commands.literal("geode").executes(context -> stay(context, TpMenu::geode)))
			.then(Commands.literal("ask")
				.then(Commands.argument("player", EntityArgument.player())
					.executes(context -> {
						ServerPlayer asker = context.getSource().getPlayerOrException();
						if (!Access.allowed(asker)) {
							TpMenu.refuse(asker);
							return 0;
						}
						Requests.ask(asker, EntityArgument.getPlayer(context, "player"));
						return 1;
					})))
			// The other way about: they travel, so it is their teleporting that is asked about,
			// inside Requests.bring.
			.then(Commands.literal("bring")
				.then(Commands.argument("player", EntityArgument.player())
					.executes(context -> {
						ServerPlayer asker = context.getSource().getPlayerOrException();
						if (!Access.allowed(asker)) {
							TpMenu.refuse(asker);
							return 0;
						}
						Requests.bring(asker, EntityArgument.getPlayer(context, "player"));
						return 1;
					})))
			.then(Commands.literal("accept")
				.then(Commands.argument("player", EntityArgument.player())
					.executes(context -> {
						Requests.accept(context.getSource().getPlayerOrException(), EntityArgument.getPlayer(context, "player"));
						return 1;
					})))
			.then(Commands.literal("deny")
				.then(Commands.argument("player", EntityArgument.player())
					.executes(context -> {
						Requests.deny(context.getSource().getPlayerOrException(), EntityArgument.getPlayer(context, "player"));
						return 1;
					})))
			.then(Commands.literal("grant")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(Commands.argument("players", EntityArgument.players())
					.executes(context -> give(context.getSource(), EntityArgument.getPlayers(context, "players"), true))))
			.then(Commands.literal("revoke")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(Commands.argument("players", EntityArgument.players())
					.executes(context -> give(context.getSource(), EntityArgument.getPlayers(context, "players"), false)))));
	}

	/**
	 * Anything that is a use of the menu, behind the same door the menu is. A trip out of a held world
	 * asks whether to leave it, inside the trip, where it is known where it goes.
	 */
	private static int run(CommandContext<CommandSourceStack> context,
			java.util.function.Consumer<ServerPlayer> action) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		if (!Access.allowed(player)) {
			TpMenu.refuse(player);
			return 0;
		}
		action.accept(player);
		return 1;
	}

	/** One that is no trip out (a place saved or changed, the geode's own door): refused in a held world, as ever. */
	private static int stay(CommandContext<CommandSourceStack> context,
			java.util.function.Consumer<ServerPlayer> action) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		if (Access.allowed(player) && Trips.inHeldWorld(player)) {
			Trips.refuseOut(player);
			return 0;
		}
		return run(context, action);
	}

	private static void newPlace(ServerPlayer player, String name) {
		var held = player.getMainHandItem();
		Places.add(player, Places.Spot.of(player), held.isEmpty() ? Picture.of("minecraft:writable_book")
			: Picture.of(held, player.registryAccess()), name);
	}

	/** One of the player's own places by name, or null once they have been told there is none. */
	private static Places.Place mine(ServerPlayer player, String name) {
		int index = Places.indexOf(player, name);
		if (index >= 0) return Places.mine(player).get(index).place();
		Trips.say(player, "You have no place by that name");
		return null;
	}

	private static int give(CommandSourceStack source, Collection<ServerPlayer> players, boolean given) {
		for (ServerPlayer player : players) {
			Access.set(player, given);
			if (given) {
				player.sendSystemMessage(Component.literal("You can teleport now: /tpme, or bind \"Teleport Menu\" in your controls"));
			}
		}
		String names = String.join(", ", players.stream().map(p -> p.getGameProfile().name()).toList());
		source.sendSuccess(() -> Component.literal((given ? "Gave teleporting to " : "Took teleporting from ") + names), true);
		if (TpConfig.everyone()) {
			source.sendSuccess(() -> Component.literal("Everyone has it right now anyway: the access setting is \"everyone\""), false);
		}
		return players.size();
	}

	/** Shares one of the player's own places, or makes one private: theirs, or for an op, anyone's shared one. */
	private static void setShared(ServerPlayer player, String name, boolean share) {
		int index = Places.indexOf(player, name);
		if (index >= 0) {
			if (Places.mine(player).get(index).shared() == share) Trips.say(player, name + " is " + (share ? "shared" : "private") + " already");
			else Places.toggleShared(player, index);
		} else {
			SharedPlaces.Shared shared = share ? null : Places.sharedNamed(player, name);
			if (shared != null) Places.changeShared(player, shared, false);
			else Trips.say(player, "You have no place by that name");
		}
		TpMenu.refreshAll(player.level().getServer());
	}
}
