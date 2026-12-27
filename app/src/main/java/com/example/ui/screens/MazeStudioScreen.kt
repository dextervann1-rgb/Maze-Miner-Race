package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.Biome
import com.example.engine.CustomMazeBlueprint
import com.example.engine.MazeStudioEngine
import com.example.engine.START_X
import com.example.engine.START_Y
import com.example.engine.StudioBrush
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.EmeraldGem
import com.example.ui.theme.ForgedGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MysticAmethyst
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RivalCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TileCrystal
import com.example.ui.theme.TileDirt
import com.example.ui.theme.TileExplosive
import com.example.ui.theme.TileFinish
import com.example.ui.theme.TileIron
import com.example.ui.theme.TileLava
import com.example.ui.theme.TileStone
import com.example.ui.theme.VolcanicOrange

/**
 * Interactive 15×15 Visual Tile-Painter Maze Studio ("Super Mario Maker" style):
 * Paint walls, TNT chains, Lava, Gems, Beacons, and Finish Portals, then play & verify
 * or export compact `MMR1:...` share codes for friends.
 */
@Composable
fun MazeStudioScreen(
    initialBlueprint: CustomMazeBlueprint,
    savedMazes: List<CustomMazeBlueprint>,
    onBlueprintChange: (CustomMazeBlueprint) -> Unit,
    onSaveMaze: (CustomMazeBlueprint) -> Unit,
    onPlayCustomMaze: (CustomMazeBlueprint) -> Unit,
    onImportCode: (String) -> CustomMazeBlueprint?,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    var selectedBrush by remember { mutableStateOf(StudioBrush.DIRT) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importCodeDraft by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf<String?>(null) }

    val validation = remember(initialBlueprint) { MazeStudioEngine.validate(initialBlueprint) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianDeep)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Studio Bar
            Surface(
                color = ObsidianSurface,
                border = BorderStroke(0.5.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("studio_back_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = TextPrimary
                            )
                        }
                        Column {
                            Text(
                                text = "Maze Studio Builder",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = ForgedGold
                            )
                            Text(
                                text = "Paint 15×15 arenas • Beat to verify • Share MMR1 code",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = { showImportDialog = true },
                            modifier = Modifier.testTag("studio_import_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = "Import Maze Code", tint = CrystalCyan)
                        }
                        IconButton(
                            onClick = {
                                onBlueprintChange(
                                    MazeStudioEngine.createStarterBlueprint(
                                        title = initialBlueprint.title,
                                        biome = initialBlueprint.biome
                                    )
                                )
                            },
                            modifier = Modifier.testTag("studio_reset_template_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Reset Template", tint = TextSecondary)
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Title & Biome Picker
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = initialBlueprint.title,
                                onValueChange = { onBlueprintChange(initialBlueprint.copy(title = it.take(28))) },
                                label = { Text("Arena Name") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ForgedGold,
                                    unfocusedBorderColor = ObsidianBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("studio_title_input")
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(Biome.entries) { biome ->
                                    val selected = biome == initialBlueprint.biome
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onBlueprintChange(initialBlueprint.copy(biome = biome)) },
                                        label = { Text(biome.wireName, fontWeight = FontWeight.Bold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = CrystalCyan,
                                            selectedLabelColor = ObsidianDeep,
                                            containerColor = ObsidianDeep,
                                            labelColor = TextSecondary
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Validation Status Pill
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (validation.isValid) EmeraldGem.copy(alpha = 0.14f) else RivalCrimson.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, if (validation.isValid) EmeraldGem else RivalCrimson),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (validation.isValid) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = if (validation.isValid) EmeraldGem else RivalCrimson,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = validation.summary + if (initialBlueprint.verifiedByCreator) " • ✓ Creator Verified" else "",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (validation.isValid) EmeraldGem else RivalCrimson
                            )
                        }
                    }
                }

                // Interactive 15×15 Tile Painter Canvas
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.5.dp, ForgedGold.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(10.dp)
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianDeep)
                                .testTag("studio_painter_canvas")
                        ) {
                            val size = initialBlueprint.boardSize
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(initialBlueprint, selectedBrush) {
                                        detectTapGestures { offset ->
                                            val cell = minOf(this.size.width, this.size.height) / size.toFloat()
                                            if (cell > 0f) {
                                                val gx = (offset.x / cell).toInt().coerceIn(0, size - 1)
                                                val gy = (offset.y / cell).toInt().coerceIn(0, size - 1)
                                                onBlueprintChange(MazeStudioEngine.paintCell(initialBlueprint, gx, gy, selectedBrush))
                                            }
                                        }
                                    }
                                    .pointerInput(initialBlueprint, selectedBrush) {
                                        var working = initialBlueprint
                                        detectDragGestures(
                                            onDragStart = { working = initialBlueprint },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                val cell = minOf(this.size.width, this.size.height) / size.toFloat()
                                                if (cell > 0f) {
                                                    val gx = (change.position.x / cell).toInt().coerceIn(0, size - 1)
                                                    val gy = (change.position.y / cell).toInt().coerceIn(0, size - 1)
                                                    val next = MazeStudioEngine.paintCell(working, gx, gy, selectedBrush)
                                                    if (next != working) {
                                                        working = next
                                                        onBlueprintChange(next)
                                                    }
                                                }
                                            }
                                        )
                                    }
                            ) {
                                val cell = minOf(this.size.width, this.size.height) / size.toFloat()
                                for (y in 0 until size) {
                                    for (x in 0 until size) {
                                        val left = x * cell
                                        val top = y * cell
                                        val isOuter = x == 0 || y == 0 || x == size - 1 || y == size - 1
                                        val isStart = x == START_X && y == START_Y
                                        val brush = initialBlueprint.tiles["$x,$y"] ?: StudioBrush.FLOOR
                                        val fill = when {
                                            isOuter -> Color(0xFF1E293B)
                                            isStart -> EmeraldGem
                                            else -> brushColor(brush)
                                        }
                                        drawRoundRect(
                                            color = fill,
                                            topLeft = Offset(left + 1f, top + 1f),
                                            size = Size(cell - 2f, cell - 2f),
                                            cornerRadius = CornerRadius(cell * 0.16f, cell * 0.16f)
                                        )
                                        // Distinct geometric symbol overlays for Beacons, Finish, TNT, Gems, Start
                                        val cx = left + cell / 2f
                                        val cy = top + cell / 2f
                                        when {
                                            isStart -> drawCircle(Color.White, radius = cell * 0.22f, center = Offset(cx, cy))
                                            brush == StudioBrush.BEACON -> {
                                                drawCircle(Color.White, radius = cell * 0.25f, center = Offset(cx, cy), style = Stroke(2.2f))
                                                drawCircle(ForgedGold, radius = cell * 0.12f, center = Offset(cx, cy))
                                            }
                                            brush == StudioBrush.FINISH -> {
                                                drawCircle(Color.White, radius = cell * 0.30f, center = Offset(cx, cy), style = Stroke(2.5f))
                                            }
                                            brush == StudioBrush.TNT -> {
                                                drawCircle(Color(0xFFFEF08A), radius = cell * 0.18f, center = Offset(cx, cy))
                                            }
                                            brush == StudioBrush.GEM -> {
                                                drawCircle(CrystalCyan, radius = cell * 0.22f, center = Offset(cx, cy))
                                            }
                                            else -> Unit
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Brush Selector Bar
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "TAP OR DRAG TO PAINT • ACTIVE BRUSH: ${selectedBrush.label.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = TextSecondary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(StudioBrush.entries) { brush ->
                                val selected = brush == selectedBrush
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedBrush = brush },
                                    label = {
                                        Text(
                                            text = "${brush.shortGlyph} ${brush.label}",
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ForgedGold,
                                        selectedLabelColor = ObsidianDeep,
                                        containerColor = ObsidianCard,
                                        labelColor = TextPrimary
                                    ),
                                    modifier = Modifier.testTag("studio_brush_${brush.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // Primary Action Row: Play & Verify, Save, Share MMR1 Code
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onSaveMaze(initialBlueprint)
                                onPlayCustomMaze(initialBlueprint)
                            },
                            enabled = validation.isValid,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ForgedGold,
                                contentColor = ObsidianDeep
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("studio_play_verify_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "PLAY & VERIFY CUSTOM MAZE",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSaveMaze(initialBlueprint) },
                                enabled = validation.isValid,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, EmeraldGem.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("studio_save_button")
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null, tint = EmeraldGem, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("SAVE", color = EmeraldGem, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    val code = MazeStudioEngine.encodeShareCode(initialBlueprint)
                                    val shareBody = "Try my custom Maze Miner Race arena '${initialBlueprint.title}'!\nPaste this code in Maze Studio → Import:\n$code"
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareBody)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Custom Maze Code"))
                                },
                                enabled = validation.isValid,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, CrystalCyan.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("studio_share_code_button")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, tint = CrystalCyan, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("SHARE CODE", color = CrystalCyan, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Saved Studio Vault
                if (savedMazes.isNotEmpty()) {
                    item {
                        Text(
                            text = "MY SAVED STUDIO ARENAS (${savedMazes.size})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = CrystalCyan
                        )
                    }
                    items(savedMazes, key = { it.id + it.title }) { saved ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = saved.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimary
                                        )
                                        if (saved.verifiedByCreator) {
                                            Icon(
                                                Icons.Filled.Verified,
                                                contentDescription = "Creator Verified",
                                                tint = EmeraldGem,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${saved.biome.wireName} • 15×15 • ${saved.tiles.values.count { it == StudioBrush.BEACON }} Beacons",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { onBlueprintChange(saved) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text("EDIT", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                    Button(
                                        onClick = { onPlayCustomMaze(saved) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EmeraldGem,
                                            contentColor = ObsidianDeep
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("PLAY", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = ObsidianCard,
            titleContentColor = CrystalCyan,
            textContentColor = TextSecondary,
            title = { Text("Import Custom Maze Code", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Paste an MMR1:... code shared by a friend to load and race their arena.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = importCodeDraft,
                        onValueChange = {
                            importCodeDraft = it
                            importError = null
                        },
                        placeholder = { Text("MMR1:...", fontFamily = MonoFontFamily) },
                        singleLine = false,
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CrystalCyan,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_import_code_field")
                    )
                    if (importError != null) {
                        Text(importError.orEmpty(), style = MaterialTheme.typography.labelSmall, color = RivalCrimson)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = onImportCode(importCodeDraft)
                        if (parsed != null) {
                            onBlueprintChange(parsed)
                            importCodeDraft = ""
                            showImportDialog = false
                        } else {
                            importError = "Invalid MMR1 maze code. Check and try again."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrystalCyan, contentColor = ObsidianDeep),
                    modifier = Modifier.testTag("studio_import_confirm_button")
                ) {
                    Text("Load Arena", fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

private fun brushColor(brush: StudioBrush): Color = when (brush) {
    StudioBrush.FLOOR -> Color(0xFF0F172A)
    StudioBrush.DIRT -> TileDirt
    StudioBrush.STONE -> TileStone
    StudioBrush.IRON -> TileIron
    StudioBrush.CRYSTAL -> TileCrystal
    StudioBrush.TNT -> TileExplosive
    StudioBrush.LAVA -> TileLava
    StudioBrush.GEM -> Color(0xFF134E4A)
    StudioBrush.BEACON -> ForgedGold.copy(alpha = 0.85f)
    StudioBrush.FINISH -> TileFinish
}
