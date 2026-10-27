package com.example.data.materials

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
        return runCatching {
            val response = api.getCompoundByCas(cleanCas)
            val properties = response.propertyTable?.properties
            if (properties.isNullOrEmpty()) {
                throw NoSuchElementException("No compound found for CAS $cleanCas")
            }
            properties.first()
        }
    }
}
