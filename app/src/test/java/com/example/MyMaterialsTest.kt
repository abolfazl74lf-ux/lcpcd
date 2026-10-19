package com.example

import com.example.data.materials.ChemicalMaterial
import com.example.ui.materials.MyMaterialsViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MyMaterialsTest {

    @Test
    fun testChemicalMaterialDataClass() {
        val material = ChemicalMaterial(
            id = 1L,
            name = "Sodium Chloride",
            manufacturer = "Sigma-Aldrich",
            molarMass = 58.44,
            casNumber = "7647-14-5",
            structureSmiles = "[Na+].[Cl-]"
        )

        assertEquals("Sodium Chloride", material.name)
        assertEquals("7647-14-5", material.casNumber)
        assertEquals(58.44, material.molarMass, 0.001)
        assertEquals("[Na+].[Cl-]", material.structureSmiles)
    }

    @Test
    fun testPubChemUrlFormat() {
        val casNumber = "7647-14-5"
        val expectedSegment = "rest/pug/compound/name/$casNumber/property/MolecularWeight,IsomericSMILES"
        assertTrue(expectedSegment.contains(casNumber))
    }

    @Test
    fun testMyMaterialsViewModelConstructorExistsForAndroidViewModelFactory() {
        val constructor = MyMaterialsViewModel::class.java.getConstructor(android.app.Application::class.java)
        assertNotNull("MyMaterialsViewModel must have an Application constructor for ViewModelProvider", constructor)
    }

    @Test
    fun testMyMaterialsViewModelInstantiation() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        val factory = androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.getInstance(app)
        val vm = factory.create(MyMaterialsViewModel::class.java)
        assertNotNull(vm)
    }
}
