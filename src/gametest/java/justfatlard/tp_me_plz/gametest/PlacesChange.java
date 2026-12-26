package justfatlard.tp_me_plz.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import java.lang.reflect.Field;
import java.util.List;
import java.util.function.Consumer;
import justfatlard.pandorical.api.ItemIcons;
import justfatlard.pandorical.gametest.Smoke;
import justfatlard.tp_me_plz.Access;
import justfatlard.tp_me_plz.Places;
import justfatlard.tp_me_plz.SharedPlaces;
import justfatlard.tp_me_plz.TpMenu;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Pressed with the mouse in the menu itself: a place pictured by what is held, looking as that one
 * does and telling nobody what is in it; then its picture changed and its name kept, its name
 * changed and its picture kept, private and shared, always where it was and never two of a name.
 */
public final class PlacesChange implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, "tp-me-plz", session -> {
			session.onServer(s -> {
				ServerPlayer me = session.player();
				Access.set(me, true);
				while (!Places.mine(me).isEmpty()) Places.delete(me, 0);
				ItemStack box = new ItemStack(Items.SHULKER_BOX);
				box.set(DataComponents.CUSTOM_NAME, Component.literal("Loot"));
				box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 7))));
				me.setItemInHand(InteractionHand.MAIN_HAND, box);
				TpMenu.openFor(me);
			});
			context.waitTicks(20);
			press(context, "new");
			context.takeScreenshot("place-new");
			press(context, "held");
			session.onServer(s -> {
				ServerPlayer me = session.player();
				Places.Place made = only(me);
				check(made.icon().equals("minecraft:shulker_box") && made.name().equals("Loot"), "what was held made " + made);
				var look = ItemIcons.read(made.look(), s.registryAccess()).orElseThrow(() -> new AssertionError("the held box's own look was not kept"));
				ItemStack shown = new ItemStack(Items.SHULKER_BOX);
				shown.applyComponents(look);
				check(shown.getHoverName().getString().equals("Loot"), "the picture is not the box that was held");
				check(shown.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream().findAny().isEmpty(),
					"the picture tells everyone what is in the box");
				Places.add(me, new Places.Spot(me.level().dimension(), me.getX(), me.getY(), me.getZ(), 0F, 0F), "minecraft:bell", "Bell");
				me.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TRIDENT));
				TpMenu.openFor(me);
			});
			context.waitTicks(20);

			press(context, "edit:place:0");
			press(context, "held");
			session.onServer(s -> {
				Places.Place now = Places.mine(session.player()).get(0).place();
				check(now.icon().equals("minecraft:trident") && now.look().isEmpty() && now.name().equals("Loot"), "a new picture made it " + now);
			});

			press(context, "edit:place:0");
			type(context, "Bell");
			press(context, "save");
			session.onServer(s -> {
				ServerPlayer me = session.player();
				Places.Place now = Places.mine(me).get(0).place();
				check(now.icon().equals("minecraft:trident") && now.name().equals("Bell 2"), "a name another place has made it " + now);
				Places.toggleShared(me, 0);
				TpMenu.openFor(me);
			});
			context.waitTicks(20);

			context.takeScreenshot("places");
			// Shared, it stands after the private ones
			press(context, "edit:place:1");
			type(context, "Harbor");
			context.takeScreenshot("place-edit");
			press(context, "pic:0");
			session.onServer(s -> {
				ServerPlayer me = session.player();
				Places.Own now = Places.mine(me).get(1);
				check(now.shared() && now.place().name().equals("Harbor") && now.place().icon().equals("minecraft:oak_door"), "changed while shared, it is " + now);
				check(SharedPlaces.listed(s).size() == 1, "changed while shared, there are " + SharedPlaces.listed(s).size() + " of it");
				check(now.place().dimension() == me.level().dimension() && now.place().x() == me.getX(), "it moved when it was changed");
				check(Places.mine(me).size() == 2, "changing places left " + Places.mine(me).size() + " of 2");
				Places.delete(me, 1);
				Places.delete(me, 0);
			});
		});
		System.out.println("[tp-me-plz-test] PASSED PlacesChange");
	}

	private static Places.Place only(ServerPlayer player) {
		check(Places.mine(player).size() == 1, "there are " + Places.mine(player).size() + " places, not the one just made");
		return Places.mine(player).get(0).place();
	}

	private static void type(ClientGameTestContext context, String text) {
		at(context, "name", component -> {
			try {
				Field box = component.getClass().getDeclaredField("editBox");
				box.setAccessible(true);
				((net.minecraft.client.gui.components.EditBox) box.get(component)).setValue(text);
			} catch (ReflectiveOperationException e) {
				throw new AssertionError("cannot type a name", e);
			}
		});
	}

	private static void press(ClientGameTestContext context, String id) {
		at(context, id, component -> {
			try {
				double x = ((Number) component.getClass().getMethod("getX").invoke(component)).doubleValue() + 4;
				double y = ((Number) component.getClass().getMethod("getY").invoke(component)).doubleValue() + 4;
				Minecraft client = Minecraft.getInstance();
				check(y < client.getWindow().getGuiScaledHeight(), id + " is off the bottom of the window");
				client.gui.screen().mouseClicked(new MouseButtonEvent(x, y, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), false);
			} catch (ReflectiveOperationException e) {
				throw new AssertionError("cannot tell where " + id + " is", e);
			}
		});
	}

	// Pandorical's client classes are not on this mod's test compile path, so they are reached by name.
	private static void at(ClientGameTestContext context, String id, Consumer<Object> then) {
		context.runOnClient(client -> {
			check(client.gui.screen() != null, "no screen is open to find " + id + " on");
			Object found = find(client.gui.screen(), id);
			check(found != null, "nothing on the screen is " + id);
			then.accept(found);
		});
		context.waitTicks(20);
	}

	/** Through the screen and any scroll panel in it. */
	private static Object find(Object owner, String id) {
		for (String name : new String[] {"components", "children"}) {
			for (Class<?> type = owner.getClass(); type != null; type = type.getSuperclass()) {
				try {
					Field field = type.getDeclaredField(name);
					field.setAccessible(true);
					Object held = field.get(owner);
					if (!(held instanceof List<?> list)) {
						Object inside = held == null || !held.getClass().getName().contains("pandorical") ? null : find(held, id);
						if (inside != null) return inside;
						continue;
					}
					for (Object component : list) {
						if (!component.getClass().getName().contains("pandorical")) continue;
						if (id.equals(component.getClass().getMethod("getId").invoke(component))) return component;
						Object inside = find(component, id);
						if (inside != null) return inside;
					}
				} catch (NoSuchFieldException none) {
					// Not one that holds any
				} catch (ReflectiveOperationException e) {
					throw new AssertionError("cannot look over " + owner, e);
				}
			}
		}
		return null;
	}

	private static void check(boolean holds, String otherwise) {
		if (!holds) throw new AssertionError(otherwise);
	}
}
