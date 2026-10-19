cat << 'INNER_EOF' > replacement.txt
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
                        val color by androidx.compose.animation.animateColorAsState(
                            targetValue = if (dismissState.targetValue != SwipeToDismissBoxValue.Settled) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                androidx.compose.ui.graphics.Color.Transparent
                            }
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .androidx.compose.foundation.background(color, shape = MaterialTheme.shapes.medium)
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
INNER_EOF

sed -i -e '/@Composable/,/}$/!b' -e '/fun SavedOfflineTab(/!b' -e '187,251c\' -e "$(cat replacement.txt | sed 's/$/\\/')" app/src/main/java/com/example/ui/safety/sds/OfflineSdsScreen.kt
# Actually, the above sed command is brittle. Let's use perl to replace the function.

perl -0777 -pi -e 's/\@Composable\nfun SavedOfflineTab.*?\n\}//s' app/src/main/java/com/example/ui/safety/sds/OfflineSdsScreen.kt
cat replacement.txt >> app/src/main/java/com/example/ui/safety/sds/OfflineSdsScreen.kt

