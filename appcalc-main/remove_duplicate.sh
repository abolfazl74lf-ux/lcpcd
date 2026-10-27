perl -0777 -pi -e 's/\@OptIn\(ExperimentalMaterial3Api::class\)\n\@Composable\nfun SavedOfflineTab\([\s\S]*?\}\n\}\n\}\n\Z//s' app/src/main/java/com/example/ui/safety/sds/OfflineSdsScreen.kt
