    suspend fun downloadAndSaveSds(
        result: RemoteSdsResult,
        onProgress: (Float) -> Unit
    ): Result<OfflineSdsEntity> = withContext(Dispatchers.IO) {
        try {
            val sdsDir = File(context.filesDir, "sds_documents")
            if (!sdsDir.exists()) {
                sdsDir.mkdirs()
            }

            // Create unique filename based on CAS or UUID
            val safeCas = if (result.casNumber.isNotBlank() && result.casNumber != "N/A") {
                result.casNumber.replace(Regex("[^a-zA-Z0-9.-]"), "_")
            } else {
                UUID.randomUUID().toString()
            }
            val fileName = "${safeCas}.pdf"
            val file = File(sdsDir, fileName)

            onProgress(0.5f)
            PdfGenerator.generateSdsPdf(result, file)
            onProgress(1.0f)
            
            val fileSizeFormatted = formatFileSize(file.length())
            val ghsSymbolsJson = listAdapter.toJson(result.ghsHazardCodes)
            
            val entity = OfflineSdsEntity(
                chemicalName = result.chemicalName,
                casNumber = result.casNumber,
                molecularFormula = result.molecularFormula,
                sourceName = result.source.displayName,
                localPdfPath = file.absolutePath,
                fileSizeFormatted = fileSizeFormatted,
                ghsSymbolsJson = ghsSymbolsJson,
                dateAddedTimestamp = System.currentTimeMillis(),
                customTags = result.signalWord ?: ""
            )
            
            val insertedId = sdsDao.insertSds(entity)
            Result.success(entity.copy(id = insertedId))
            
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
