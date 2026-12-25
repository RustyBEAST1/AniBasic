package app.anibasic.android.ui.components

import androidx.compose.ui.semantics.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsComponentsTest {

    @Test
    fun `choice row kinds map to the correct accessibility roles`() {
        assertEquals(Role.RadioButton, choiceRowSemantics(ChoiceRowKind.Radio).role)
        assertEquals(Role.Checkbox, choiceRowSemantics(ChoiceRowKind.Checkbox).role)
        assertEquals(Role.Switch, choiceRowSemantics(ChoiceRowKind.Switch).role)
        assertEquals(Role.Button, choiceRowSemantics(ChoiceRowKind.Action).role)
        assertNull(choiceRowSemantics(ChoiceRowKind.Info).role)
    }

    @Test
    fun `only radio rows expose selected and only checkbox or switch rows expose toggle state`() {
        assertTrue(choiceRowSemantics(ChoiceRowKind.Radio).exposesSelected)
        assertFalse(choiceRowSemantics(ChoiceRowKind.Checkbox).exposesSelected)
        assertFalse(choiceRowSemantics(ChoiceRowKind.Switch).exposesSelected)
        assertFalse(choiceRowSemantics(ChoiceRowKind.Action).exposesSelected)
        assertFalse(choiceRowSemantics(ChoiceRowKind.Info).exposesSelected)

        assertFalse(choiceRowSemantics(ChoiceRowKind.Radio).usesToggleState)
        assertTrue(choiceRowSemantics(ChoiceRowKind.Checkbox).usesToggleState)
        assertTrue(choiceRowSemantics(ChoiceRowKind.Switch).usesToggleState)
        assertFalse(choiceRowSemantics(ChoiceRowKind.Action).usesToggleState)
        assertFalse(choiceRowSemantics(ChoiceRowKind.Info).usesToggleState)
    }

    @Test
    fun `action rows are buttons without selection or toggle state`() {
        val semantics = choiceRowSemantics(ChoiceRowKind.Action)
        assertEquals(Role.Button, semantics.role)
        assertFalse(semantics.exposesSelected)
        assertFalse(semantics.usesToggleState)
        assertTrue(semantics.interactive)
    }

    @Test
    fun `info rows never become interactive and never request a click handler`() {
        val semantics = choiceRowSemantics(ChoiceRowKind.Info, enabled = true, hasOnClick = true)
        assertNull(semantics.role)
        assertFalse(semantics.interactive)
        assertNull(choiceRowOnClick(ChoiceRowKind.Info, enabled = true, onClick = {}))
    }

    @Test
    fun `disabled rows are non-interactive and drop their click handler`() {
        ChoiceRowKind.entries.filter { it != ChoiceRowKind.Info }.forEach { kind ->
            val semantics = choiceRowSemantics(kind, enabled = false, hasOnClick = true)
            assertFalse(kind.name, semantics.interactive)
            assertEquals(
                choiceRowSemantics(kind, enabled = true, hasOnClick = true).role,
                semantics.role,
            )
            assertNull(kind.name, choiceRowOnClick(kind, enabled = false, onClick = {}))
        }
    }

    @Test
    fun `rows without a click callback are non-interactive`() {
        val semantics = choiceRowSemantics(ChoiceRowKind.Radio, enabled = true, hasOnClick = false)
        assertFalse(semantics.interactive)
        assertNull(choiceRowOnClick(ChoiceRowKind.Radio, enabled = true, onClick = null))
    }

    @Test
    fun `enabled interactive rows receive the single click callback once`() {
        val callback: () -> Unit = {}
        ChoiceRowKind.entries.filter { it != ChoiceRowKind.Info }.forEach { kind ->
            assertSame(callback, choiceRowOnClick(kind, enabled = true, onClick = callback))
        }
    }
}
