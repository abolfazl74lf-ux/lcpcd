package com.example.ui.calculators.structure

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class StructureAnalyzerViewModel : ViewModel() {

    private val _smiles = MutableStateFlow("")
    val smiles: StateFlow<String> = _smiles.asStateFlow()

    private val _iupacName = MutableStateFlow("")
    val iupacName: StateFlow<String> = _iupacName.asStateFlow()

    private val _molecularWeight = MutableStateFlow("")
    val molecularWeight: StateFlow<String> = _molecularWeight.asStateFlow()

    private val _inchiKey = MutableStateFlow("")
    val inchiKey: StateFlow<String> = _inchiKey.asStateFlow()

    private val _pubchemCid = MutableStateFlow("")
    val pubchemCid: StateFlow<String> = _pubchemCid.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var searchJob: Job? = null

    fun analyzeSmiles(newSmiles: String) {
        _smiles.value = newSmiles
        searchJob?.cancel()

        if (newSmiles.isBlank()) {
            _iupacName.value = ""
            _molecularWeight.value = ""
            _inchiKey.value = ""
            _pubchemCid.value = ""
            _isLoading.value = false
            return
        }

        searchJob = viewModelScope.launch(Dispatchers.IO) {
            fetchPubChemDataBySmiles(newSmiles)
        }
    }

    fun resolveChemicalName(query: String, onSmilesResolved: (String) -> Unit) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return

        searchJob?.cancel()
        searchJob = viewModelScope.launch(Dispatchers.IO) {
            _isLoading.value = true
            try {
                val encoded = URLEncoder.encode(trimmed, "UTF-8")
                val urlString = "https://pubchem.ncbi.nlm.nih.gov/rest/pug/compound/name/$encoded/property/CanonicalSMILES,IsomericSMILES,IUPACName,MolecularWeight,InChIKey/JSON"
                val url = URL(urlString)
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 5000
                connection.readTimeout = 5000

                if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                    val response = connection.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(response)
                    val props = json.optJSONObject("PropertyTable")
                        ?.optJSONArray("Properties")
                        ?.optJSONObject(0)

                    if (props != null) {
                        val cid = props.optInt("CID", 0)
                        val resolvedSmiles = props.optString("CanonicalSMILES")
                            .ifBlank { props.optString("IsomericSMILES") }
                        val iupac = props.optString("IUPACName", trimmed)
                        val mw = props.optDouble("MolecularWeight", 0.0)
                        val key = props.optString("InChIKey", "")

                        _iupacName.value = iupac
                        _molecularWeight.value = if (mw > 0.0) "$mw g/mol" else ""
                        _inchiKey.value = key
                        _pubchemCid.value = if (cid > 0) "CID $cid" else ""
                        if (resolvedSmiles.isNotBlank()) {
                            _smiles.value = resolvedSmiles
                            withContext(Dispatchers.Main) {
                                onSmilesResolved(resolvedSmiles)
                            }
                        }
                    } else {
                        _iupacName.value = "Compound Not Found"
                    }
                } else {
                    _iupacName.value = "Compound Not Found in PubChem"
                }
                connection.disconnect()
            } catch (e: Exception) {
                _iupacName.value = "Offline / Resolver unavailable"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun fetchPubChemDataBySmiles(smilesString: String) {
        _isLoading.value = true
        try {
            val encodedSmiles = URLEncoder.encode(smilesString, "UTF-8")
            val urlString = "https://pubchem.ncbi.nlm.nih.gov/rest/pug/compound/smiles/$encodedSmiles/property/IUPACName,MolecularWeight,InChIKey/JSON"
            val url = URL(urlString)
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 5000
            connection.readTimeout = 5000

            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(response)
                val propertyTable = json.optJSONObject("PropertyTable")
                val properties = propertyTable?.optJSONArray("Properties")

                if (properties != null && properties.length() > 0) {
                    val props = properties.getJSONObject(0)
                    val cid = props.optInt("CID", 0)
                    val iupac = props.optString("IUPACName", "Unknown/Not Available")
                    val mw = props.optDouble("MolecularWeight", 0.0)
                    val key = props.optString("InChIKey", "")

                    _iupacName.value = iupac
                    _molecularWeight.value = if (mw > 0.0) "$mw g/mol" else "Unknown"
                    _inchiKey.value = key
                    _pubchemCid.value = if (cid > 0) "CID $cid" else ""
                } else {
                    _iupacName.value = "Not Found in PubChem"
                    _molecularWeight.value = ""
                    _inchiKey.value = ""
                    _pubchemCid.value = ""
                }
            } else {
                _iupacName.value = "Custom Structure (Unindexed in PubChem)"
                _molecularWeight.value = ""
                _inchiKey.value = ""
                _pubchemCid.value = ""
            }
            connection.disconnect()
        } catch (e: Exception) {
            _iupacName.value = "Offline Mode (Local Properties Active)"
            _molecularWeight.value = ""
        } finally {
            _isLoading.value = false
        }
    }
}
