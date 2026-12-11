package justfatlard.tp_me_plz;

import justfatlard.pandorical.api.MapMarker;
import justfatlard.pandorical.api.PandoricalApi;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Places on every map that reads Pandorical's markers, the minimap among them: each shared place for
 * everyone, and each player's private places for that player alone, so keeping a place private keeps
 * it off everyone else's map. Its own class, since it names types a Pandorical before 15.47.0 lacks.
 */
public final class PlaceMarkers {
	public static final String SHARED = Main.MOD_ID + ":shared_place";
	public static final String OWN = Main.MOD_ID + ":own_place";

	private PlaceMarkers() {}

	static void register() {
		PandoricalApi.maps().markers(new MapMarker.Kind(SHARED, "Shared places", 0xFFFF9DE2, "minecraft:pink_banner"),
			PlaceMarkers::shared);
		PandoricalApi.maps().markers(new MapMarker.Kind(OWN, "Your places", 0xFF6FC3FF, "minecraft:light_blue_banner"),
			PlaceMarkers::own);
	}

	private static List<MapMarker> shared(MinecraftServer server) {
		List<MapMarker> out = new ArrayList<>();
		for (SharedPlaces.Shared shared : SharedPlaces.listed(server)) {
			Places.Place place = shared.place();
			out.add(MapMarker.at(SHARED, shared.key(), place.dimension(), (int) Math.floor(place.x()), (int) Math.floor(place.z()),
				place.name()));
		}
		return out;
	}

	/** Read straight off the attachment: {@link Places#of} would move an old home over as it read. */
	private static List<MapMarker> own(MinecraftServer server) {
		List<MapMarker> out = new ArrayList<>();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			List<Places.Place> places = player.getAttached(Places.PLACES);
			if (places == null) continue;
			Set<java.util.UUID> owner = Set.of(player.getUUID());
			for (int i = 0; i < places.size(); i++) {
				Places.Place place = places.get(i);
				out.add(MapMarker.at(OWN, player.getUUID() + "/" + i, place.dimension(), (int) Math.floor(place.x()),
					(int) Math.floor(place.z()), place.name()).onlyFor(owner));
			}
		}
		return out;
	}
}
