package com.example.data.materials

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class PubChemProperty(
    @Json(name = "CID") val cid: Long? = null,
    @Json(name = "Title") val title: String? = null,
    @Json(name = "MolecularWeight") val molecularWeight: Any? = null,
    @Json(name = "IsomericSMILES") val isomericSmiles: String? = null,
    @Json(name = "CanonicalSMILES") val canonicalSmiles: String? = null,
    @Json(name = "IUPACName") val iupacName: String? = null
) {
    fun parseMolarMass(): Double {
        return when (molecularWeight) {
            is Number -> molecularWeight.toDouble()
            is String -> molecularWeight.toDoubleOrNull() ?: 0.0
            else -> 0.0
        }
    }

    fun bestSmiles(): String {
        return isomericSmiles?.takeIf { it.isNotBlank() }
            ?: canonicalSmiles?.takeIf { it.isNotBlank() }
            ?: ""
    }
}

@JsonClass(generateAdapter = true)
data class PropertyTable(
    @Json(name = "Properties") val properties: List<PubChemProperty> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PropertyTableResponse(
    @Json(name = "PropertyTable") val propertyTable: PropertyTable? = null
)

interface PubChemApi {
    @GET("rest/pug/compound/name/{casNumber}/property/MolecularWeight,IsomericSMILES,CanonicalSMILES,Title,IUPACName/JSON")
    suspend fun getCompoundByCas(
        @Path("casNumber") casNumber: String
    ): PropertyTableResponse
}

object PubChemNetworkClient {
    private const val BASE_URL = "https://pubchem.ncbi.nlm.nih.gov/"

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        })
        .build()

    val api: PubChemApi = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(PubChemApi::class.java)
}
