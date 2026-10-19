sed -i -e '187,192c\' -e '@OptIn(ExperimentalMaterial3Api::class)\
@Composable\
fun SavedOfflineTab(\
    savedFiles: List<SdsFile>,\
    isImporting: Boolean,\
    onFileClick: (SdsFile) -> Unit,\
    onDeleteClick: (SdsFile) -> Unit\
) {' app/src/main/java/com/example/ui/safety/sds/OfflineSdsScreen.kt
