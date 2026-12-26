package justfatlard.tp_me_plz;

import justfatlard.pandorical.api.ItemIcons;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/**
 * What a place is pictured by: an item, and where it was picked from somebody's hand, how that one
 * looks, so a miniature is its own build and a player's head is that player.
 *
 * @param look  the item's own components as {@link ItemIcons} packs them, or empty for a plain one
 * @param named what a place is called when nobody names it
 */
public record Picture(String icon, String look, String named) {
	/** Every place in a menu is sent at once, so one item may only add so much; past it the plain item is drawn. */
	private static final int MOST_LOOK = 8192;

	/** What is in something, or written in it, is its owner's business, and a shared place is seen by everyone. */
	private static final DataComponentType<?>[] PRIVATE = {
		DataComponents.CONTAINER, DataComponents.BUNDLE_CONTENTS, DataComponents.WRITTEN_BOOK_CONTENT,
		DataComponents.WRITABLE_BOOK_CONTENT, DataComponents.LORE, DataComponents.BLOCK_ENTITY_DATA};

	public static Picture of(String icon) {
		return new Picture(icon, "", Places.itemName(icon));
	}

	public static Picture of(ItemStack held, HolderLookup.Provider registries) {
		ItemStack shown = held.copyWithCount(1);
		for (DataComponentType<?> kept : PRIVATE) asNew(shown, kept);
		String look = ItemIcons.components(shown, registries);
		return new Picture(BuiltInRegistries.ITEM.getKey(held.getItem()).toString(), look.length() > MOST_LOOK ? "" : look,
			held.getHoverName().getString());
	}

	/** Back to what the item has when new: taking it off altogether is itself a difference, and would mark a plain item as one of its own. */
	private static <T> void asNew(ItemStack stack, DataComponentType<T> type) {
		T usual = stack.getPrototype().get(type);
		if (usual == null) stack.remove(type);
		else stack.set(type, usual);
	}
}
