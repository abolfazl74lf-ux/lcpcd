package com.example.data.sds.remote

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface PubChemApi {
    @GET("rest/pug/compound/name/{name}/cids/JSON")
    suspend fun getCidsByName(@Path("name") name: String): Response<IdentifierListResponse>

    @GET("rest/pug/compound/cid/{cid}/property/MolecularFormula,IUPACName/JSON")
    suspend fun getPropertiesByCid(@Path("cid") cid: Int): Response<PropertyTableResponse>

    @GET("rest/pug_view/data/compound/{cid}/JSON")
    suspend fun getGhsClassification(
        @Path("cid") cid: Int,
        @Query("heading") heading: String = "GHS Classification"
    ): Response<PugViewResponse>
}
