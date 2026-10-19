sed -i 's/fun GhsDiamondPlaceholder(modifier: Modifier = Modifier) {/fun GhsDiamondPlaceholder(modifier: Modifier = Modifier) {\n    Box(modifier = modifier.padding(16.dp), contentAlignment = Alignment.Center) {/g' app/src/main/java/com/example/ui/safety/GhsHazardSymbolsScreen.kt
sed -i 's/        )/        )\n    }/g' app/src/main/java/com/example/ui/safety/GhsHazardSymbolsScreen.kt
