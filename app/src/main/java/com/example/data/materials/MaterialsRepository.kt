package com.example.data.materials

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow

class MaterialsRepository(
    private val dao: ChemicalMaterialDao,
    private val api: PubChemApi = PubChemNetworkClient.api
) {
    val materials: Flow<List<ChemicalMaterial>> = dao.getAllMaterials()

    suspend fun getMaterialById(id: Long): ChemicalMaterial? = dao.getMaterialById(id)

    suspend fun saveMaterial(material: ChemicalMaterial): Long {
        return if (material.id == 0L) {
            dao.insertMaterial(material)
        } else {
            dao.updateMaterial(material)
            material.id
        }
    }

    suspend fun deleteMaterial(material: ChemicalMaterial) = dao.deleteMaterial(material)

    suspend fun deleteMaterialById(id: Long) = dao.deleteMaterialById(id)

    suspend fun fetchFromPubChem(casNumber: String): Result<PubChemProperty> {
        val cleanCas = casNumber.trim()
        if (cleanCas.isBlank()) {
            return Result.failure(IllegalArgumentException("CAS number cannot be empty"))
        }
        return try {
            val response = api.getCompoundByCas(cleanCas)
            val properties = response.propertyTable?.properties
            if (properties.isNullOrEmpty()) {
                Result.failure(NoSuchElementException("Lookup failed, please fill details manually"))
            } else {
                val first = properties.first()
                if (first.title.isNullOrBlank() &&
                    first.iupacName.isNullOrBlank() &&
                    first.parseMolarMass() <= 0.0 &&
                    first.bestSmiles().isBlank()
                ) {
                    Result.failure(NoSuchElementException("Lookup failed, please fill details manually"))
                } else {
                    Result.success(first)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
