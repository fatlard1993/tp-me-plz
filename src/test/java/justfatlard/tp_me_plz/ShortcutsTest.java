package justfatlard.tp_me_plz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import justfatlard.tp_me_plz.TpConfig.Shown;
import org.junit.jupiter.api.Test;

class ShortcutsTest {
	@Test
	void leftToTheServerIsTheServers() {
		assertEquals(Shown.OFF, Shortcuts.chosen("server", Shown.OFF, true));
		assertEquals(Shown.VISITED, Shortcuts.chosen("server", Shown.VISITED, true));
		assertEquals(Shown.ON, Shortcuts.chosen(null, Shown.ON, false));
	}

	@Test
	void aPlayersOwnChoiceWins() {
		assertEquals(Shown.ON, Shortcuts.chosen("on", Shown.OFF, true));
		assertEquals(Shown.OFF, Shortcuts.chosen("off", Shown.ON, false));
		assertEquals(Shown.VISITED, Shortcuts.chosen("visited", Shown.ON, true));
	}

	@Test
	void aChoiceThatDoesNotApplyIsTheServers() {
		assertEquals(Shown.OFF, Shortcuts.chosen("visited", Shown.OFF, false), "the death tile has no visited");
		assertEquals(Shown.ON, Shortcuts.chosen("sometimes", Shown.ON, true));
		assertEquals(Shown.ON, Shown.parse("visited", Shown.ON, false));
		assertEquals(Shown.VISITED, Shown.parse(" Visited ", Shown.ON, true));
	}

	@Test
	void visitedWaitsForTheGeode() {
		assertFalse(Shortcuts.shows(Shown.VISITED, false));
		assertTrue(Shortcuts.shows(Shown.VISITED, true));
		assertTrue(Shortcuts.shows(Shown.ON, false));
		assertFalse(Shortcuts.shows(Shown.OFF, true));
	}
}
