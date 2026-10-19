                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                context.startActivity(intent)
                            }
                        }
                    )
                } else {
                    SavedOfflineTab(
                        savedFiles = uiState.savedFiles,
                        isImporting = uiState.isImporting,
                        onFileClick = { sdsFile ->
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.provider",
                                sdsFile.file
                            )
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(uri, "application/pdf")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(intent)
                        },
                        onDeleteClick = { sdsFile ->
                            viewModel.deletePdf(sdsFile.file)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun OnlineSearchTab(
    query: String,
    onQueryChanged: (String) -> Unit,
    onSearch: (String) -> Unit
) {
    val context = LocalContext.current

    val handleSearch = { urlTemplate: (String) -> String ->
        val trimmedQuery = query.trim()
        if (trimmedQuery.isEmpty()) {
            Toast.makeText(context, "Please enter a chemical name or CAS number", Toast.LENGTH_SHORT).show()
        } else {
            val encodedQuery = URLEncoder.encode(trimmedQuery, "UTF-8")
            onSearch(urlTemplate(encodedQuery))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChanged,
                label = { Text("Chemical Name or CAS") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            
            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Tip",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Tip: The Direct PDF Search will directly return manufacturer .pdf files for instant download.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text("Search External Databases", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    handleSearch { encodedQuery ->
                        "https://www.google.com/search?q=${encodedQuery}+Safety+Data+Sheet+SDS+filetype:pdf"
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 4.dp)) {
                    Text("Direct SDS PDF Search (Google Docs)")
                    Text(
                        text = "Direct 1-click PDF download from major manufacturers",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            FilledTonalButton(
                onClick = {
                    handleSearch { encodedQuery ->
                        "https://www.fishersci.com/us/en/catalog/search/sds?keyword=${encodedQuery}"
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Search Fisher Scientific SDS")
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            FilledTonalButton(
                onClick = {
                    handleSearch { encodedQuery ->
                        "https://pubchem.ncbi.nlm.nih.gov/#query=${encodedQuery}"
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Search PubChem (NIH)")
            }

            Spacer(modifier = Modifier.height(12.dp))

            FilledTonalButton(
                onClick = {
                    handleSearch { encodedQuery ->
                        "https://www.sigmaaldrich.com/US/en/search/${encodedQuery}?focus=documents"
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Search Sigma-Aldrich Documents")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedOfflineTab(
    savedFiles: List<SdsFile>,
    isImporting: Boolean,
    onFileClick: (SdsFile) -> Unit,
    onDeleteClick: (SdsFile) -> Unit
) {
    if (isImporting) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (savedFiles.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.PictureAsPdf,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.surfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("No offline SDS PDFs saved.")
                Text("Tap the + button to import a downloaded PDF.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(savedFiles, key = { it.name }) { sdsFile ->
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = {
                        if (it == SwipeToDismissBoxValue.EndToStart || it == SwipeToDismissBoxValue.StartToEnd) {
                            onDeleteClick(sdsFile)
                            true
                        } else {
                            false
                        }
                    }
                )

                SwipeToDismissBox(
                    state = dismissState,
                    backgroundContent = {
                        val color by animateColorAsState(
                            targetValue = if (dismissState.targetValue != SwipeToDismissBoxValue.Settled) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                Color.Transparent
                            }
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(color, shape = MaterialTheme.shapes.medium)
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            if (dismissState.targetValue != SwipeToDismissBoxValue.Settled) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    },
                    content = {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onFileClick(sdsFile) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.PictureAsPdf,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sdsFile.name, style = MaterialTheme.typography.titleMedium)
                                    Text(sdsFile.sizeFormatted, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onDeleteClick(sdsFile) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                )
            }
        }
    }
}
