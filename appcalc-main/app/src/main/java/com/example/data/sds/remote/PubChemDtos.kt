package com.example.data.sds.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// 1. CID Search DTOs
@JsonClass(generateAdapter = true)
data class IdentifierListResponse(
    @Json(name = "IdentifierList") val identifierList: IdentifierList?
)

@JsonClass(generateAdapter = true)
data class IdentifierList(
    @Json(name = "CID") val cids: List<Int>?
)

// 2. Compound Property DTOs
@JsonClass(generateAdapter = true)
data class PropertyTableResponse(
    @Json(name = "PropertyTable") val propertyTable: PropertyTable?
)

@JsonClass(generateAdapter = true)
data class PropertyTable(
    @Json(name = "Properties") val properties: List<CompoundProperty>?
)

@JsonClass(generateAdapter = true)
data class CompoundProperty(
    @Json(name = "CID") val cid: Int,
    @Json(name = "MolecularFormula") val molecularFormula: String?,
    @Json(name = "IUPACName") val iupacName: String?
)

// 3. PUG View GHS DTOs
@JsonClass(generateAdapter = true)
data class PugViewResponse(
    @Json(name = "Record") val record: PugViewRecord?
)

@JsonClass(generateAdapter = true)
data class PugViewRecord(
    @Json(name = "Section") val section: List<PugViewSection>?
)

@JsonClass(generateAdapter = true)
data class PugViewSection(
    @Json(name = "TOCHeading") val tocHeading: String?,
    @Json(name = "Section") val subSections: List<PugViewSection>?,
    @Json(name = "Information") val information: List<PugViewInformation>?
)

@JsonClass(generateAdapter = true)
data class PugViewInformation(
    @Json(name = "Name") val name: String?,
    @Json(name = "Value") val value: PugViewValue?
)

@JsonClass(generateAdapter = true)
data class PugViewValue(
    @Json(name = "StringWithMarkup") val stringWithMarkup: List<PugViewStringWithMarkup>?
)

@JsonClass(generateAdapter = true)
data class PugViewStringWithMarkup(
    @Json(name = "String") val stringValue: String?
)
