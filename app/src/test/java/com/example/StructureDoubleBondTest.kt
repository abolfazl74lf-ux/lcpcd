package com.example

import androidx.compose.ui.geometry.Offset
import com.example.ui.calculators.structure.Atom
import com.example.ui.calculators.structure.Bond
import com.example.ui.calculators.structure.BondType
import com.example.ui.calculators.structure.MoleculeGraphState
import com.example.ui.calculators.structure.deserializeGraph
import com.example.ui.calculators.structure.serializeGraph
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StructureDoubleBondTest {

    @Test
    fun testBondFlipDoubleBondDefaultAndToggle() {
        val bond = Bond(
            id = 1,
            atom1Id = 1,
            atom2Id = 2,
            type = BondType.DOUBLE
        )
        assertFalse("flipDoubleBond should default to false", bond.flipDoubleBond)

        val flippedBond = bond.copy(flipDoubleBond = !bond.flipDoubleBond)
        assertTrue("flipDoubleBond should toggle to true", flippedBond.flipDoubleBond)

        val unFlippedBond = flippedBond.copy(flipDoubleBond = !flippedBond.flipDoubleBond)
        assertFalse("flipDoubleBond should toggle back to false", unFlippedBond.flipDoubleBond)
    }

    @Test
    fun testSerializationPreservesFlipDoubleBond() {
        val graph = MoleculeGraphState(
            atoms = listOf(
                Atom(id = 1, element = "C", position = Offset(100f, 100f)),
                Atom(id = 2, element = "C", position = Offset(210f, 100f))
            ),
            bonds = listOf(
                Bond(id = 1, atom1Id = 1, atom2Id = 2, type = BondType.DOUBLE, flipDoubleBond = true)
            )
        )

        val json = serializeGraph(graph)
        val deserialized = deserializeGraph(json)

        assertEquals(1, deserialized.bonds.size)
        val deserializedBond = deserialized.bonds.first()
        assertEquals(BondType.DOUBLE, deserializedBond.type)
        assertTrue("Deserialized bond must retain flipDoubleBond = true", deserializedBond.flipDoubleBond)
    }
}
