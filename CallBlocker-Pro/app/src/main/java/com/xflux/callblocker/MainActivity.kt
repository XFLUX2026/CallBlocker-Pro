package com.xflux.callblocker

import android.Manifest
import android.app.role.RoleManager
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val Navy = Color(0xFF080C12)
private val Panel = Color(0xFF151D27)
private val Mint = Color(0xFF22D3B0)
private val Lime = Color(0xFF42E6C4)
private val BlueAccent = Color(0xFF4C8DFF)
private val Muted = Color(0xFFB5C0CC)
private val Danger = Color(0xFFFF817D)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CallBlockerScreen() }
    }

    @Composable
    private fun CallBlockerScreen() {
        val roleManager = getSystemService(RoleManager::class.java)
        var roleGranted by remember { mutableStateOf(roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) }
        var protectionEnabled by remember { mutableStateOf(ProtectionSettings.isEnabled(this@MainActivity)) }
        val active = roleGranted && protectionEnabled
        var hasContactsPermission by remember { mutableStateOf(checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) }
        var allowNumber by remember { mutableStateOf("") }
        var blockNumber by remember { mutableStateOf("") }
        var dddInput by remember { mutableStateOf("") }
        var selectedTab by remember { mutableIntStateOf(0) }
        val drawerState = rememberDrawerState(DrawerValue.Closed)
        var refresh by remember { mutableIntStateOf(0) }
        var blockedCount by remember { mutableIntStateOf(0) }
        val scope = rememberCoroutineScope()
        val historyDao = remember { AppDb.get(this@MainActivity).blockedDao() }
        val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            roleGranted = roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
            if (roleGranted) {
                ProtectionSettings.setEnabled(this@MainActivity, true)
                protectionEnabled = true
            }
        }
        val contactsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            hasContactsPermission = it
            refresh++
        }
        val allowedNumbers = remember(refresh) { AllowList.manual(this@MainActivity).toList().sorted() }
        val blockedNumbers = remember(refresh) { BlockList.all(this@MainActivity).toList().sorted() }
        val allowedDdds = remember(refresh) { DddAllowList.all(this@MainActivity).toList().sorted() }

        LaunchedEffect(Unit) {
            roleGranted = roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
            protectionEnabled = ProtectionSettings.isEnabled(this@MainActivity)
            hasContactsPermission = checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
            HistoryMigration.importLegacy(this@MainActivity, historyDao)
            blockedCount = historyDao.count()
        }

        MaterialTheme(colorScheme = darkColorScheme(
            primary = Mint, secondary = BlueAccent, background = Navy, surface = Panel,
            onSurface = Color.White, surfaceVariant = Color(0xFF202A36)
        )) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                scrimColor = Color.Black.copy(alpha = .68f),
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = Color(0xFF101720),
                        drawerContentColor = Color.White,
                        modifier = Modifier.width(300.dp)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(20.dp)) {
                            XfluxLogoMark(Modifier.size(48.dp))
                            Spacer(Modifier.height(12.dp))
                            Text("XFLUX", color = Mint, fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp, fontSize = 20.sp)
                            Text("CallBlocker Pro", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text("Central de proteção", color = Muted, fontSize = 12.sp)
                        }
                        HorizontalDivider(color = Color(0xFF263342))
                        val menuItems = listOf(
                            Triple(0, Icons.Default.Shield, "Proteção"),
                            Triple(1, Icons.Default.CheckCircle, "Permitidos"),
                            Triple(2, Icons.Default.Block, "Bloqueados"),
                            Triple(3, Icons.Default.History, "Histórico"),
                            Triple(4, Icons.Default.SmartToy, "Guardião XFLUX")
                        )
                        menuItems.forEach { (index, icon, label) ->
                            NavigationDrawerItem(
                                label = { Text(label, fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium) },
                                selected = selectedTab == index,
                                onClick = { selectedTab = index; scope.launch { drawerState.close() } },
                                icon = { Icon(icon, null) },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = Color(0xFF153D3A),
                                    selectedIconColor = Mint,
                                    selectedTextColor = Color.White,
                                    unselectedIconColor = Muted,
                                    unselectedTextColor = Muted
                                )
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        NavigationDrawerItem(
                            label = { Text("Backup e restauração") },
                            selected = false,
                            onClick = { scope.launch { drawerState.close() }; startActivity(android.content.Intent(this@MainActivity, BackupActivity::class.java)) },
                            icon = { Icon(Icons.Default.CloudSync, null) },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                        Spacer(Modifier.height(16.dp))
                    }
                }
            ) {
                Scaffold(
                    containerColor = Navy,
                    floatingActionButton = {
                        if (selectedTab != 4) {
                            FloatingActionButton(
                                onClick = { selectedTab = 4 },
                                containerColor = Mint,
                                contentColor = Navy,
                                shape = CircleShape,
                                elevation = FloatingActionButtonDefaults.elevation(8.dp)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.samurai_guardian),
                                    contentDescription = "Abrir Guardião XFLUX",
                                    modifier = Modifier.size(54.dp)
                                )
                            }
                        }
                    }
                ) { padding ->
                Column(Modifier.fillMaxSize().background(Navy).padding(padding).padding(horizontal = 18.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, "Abrir menu", tint = Mint)
                        }
                        XfluxLogoMark(Modifier.size(38.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("XFLUX", color = Mint, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                            Text("CallBlocker Pro", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("Sua linha, suas regras.", color = Muted, fontSize = 11.sp)
                        }
                        if (selectedTab != 4) {
                            IconButton(onClick = { startActivity(android.content.Intent(this@MainActivity, BackupActivity::class.java)) }) {
                                Icon(Icons.Default.Settings, "Configurações", tint = Muted)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    when (selectedTab) {
                        0 -> {
                            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    RadarShield(active = active, modifier = Modifier.size(176.dp))
                                    Text(if (active) "PROTEÇÃO ATIVADA" else "PROTEÇÃO DESATIVADA",
                                        color = if (active) Lime else Danger, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                    Text(
                                        if (active) "Seu aparelho está protegido contra chamadas indesejadas."
                                        else "Filtro pausado. Nenhuma chamada será bloqueada pelo aplicativo.",
                                        color = if (active) Muted else Danger,
                                        fontSize = 12.sp
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Button(onClick = {
                                        if (active) {
                                            ProtectionSettings.setEnabled(this@MainActivity, false)
                                            protectionEnabled = false
                                        } else if (!roleGranted) {
                                            roleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
                                        } else {
                                            ProtectionSettings.setEnabled(this@MainActivity, true)
                                            protectionEnabled = true
                                        }
                                    }, modifier = Modifier.fillMaxWidth()) {
                                        Icon(if (active) Icons.Default.PowerSettingsNew else Icons.Default.Shield, null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(if (active) "Desativar proteção" else "Ativar proteção")
                                    }
                                    Text("$blockedCount chamadas bloqueadas", color = Lime, modifier = Modifier.padding(top = 10.dp))
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            Text("CENTRAL DE PROTEÇÃO", color = Mint, fontWeight = FontWeight.Bold)
                            InfoRow(Icons.Default.CheckCircle, "Permitidos", "Seus contatos e números liberados.", Lime)
                            InfoRow(Icons.Default.Block, "Bloqueio personalizado", "Números que você escolher são barrados primeiro.", Danger)
                            InfoRow(Icons.Default.Security, "Filtro automático", "Outros números não autorizados são rejeitados.", Mint)
                            Spacer(Modifier.weight(1f))
                            if (!hasContactsPermission) {
                                OutlinedButton(onClick = { contactsLauncher.launch(Manifest.permission.READ_CONTACTS) }, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Default.Contacts, null); Spacer(Modifier.width(8.dp)); Text("Autorizar leitura dos contatos")
                                }
                            }
                            Text("O Android precisa manter o CallBlocker Pro como filtro de chamadas para a proteção funcionar.",
                                color = Muted, fontSize = 11.sp)
                        }
                        1 -> {
                            Text("NÚMEROS PERMITIDOS", color = Mint, fontWeight = FontWeight.Bold)
                            Text("Estes números podem ligar mesmo sem estar na sua agenda.", color = Muted, fontSize = 12.sp)
                            Spacer(Modifier.height(8.dp))
                            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                                    Text("LIBERAR POR DDD", color = Mint, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("Qualquer número com um DDD cadastrado poderá ligar, mesmo sem estar nos contatos. Bloqueios manuais continuam tendo prioridade.",
                                        color = Muted, fontSize = 11.sp)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(value = dddInput, onValueChange = { dddInput = it.filter(Char::isDigit).take(2) },
                                            label = { Text("DDD (2 dígitos)") }, singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.weight(1f))
                                        Spacer(Modifier.width(8.dp))
                                        Button(onClick = { DddAllowList.add(this@MainActivity, dddInput); dddInput = ""; refresh++ },
                                            enabled = dddInput.length == 2) { Text("Liberar") }
                                    }
                                    if (allowedDdds.isNotEmpty()) {
                                        Text("DDDs liberados", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        allowedDdds.forEach { ddd ->
                                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                Text("DDD $ddd", color = Mint, modifier = Modifier.weight(1f))
                                                TextButton(onClick = { DddAllowList.remove(this@MainActivity, ddd); refresh++ }) {
                                                    Text("Bloquear", color = Danger)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            if (!hasContactsPermission) {
                                Button(onClick = { contactsLauncher.launch(Manifest.permission.READ_CONTACTS) }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Autorizar acesso aos contatos")
                                }
                            } else Text("Contatos da agenda: liberados automaticamente", color = Lime, fontSize = 12.sp)
                            OutlinedTextField(value = allowNumber, onValueChange = { allowNumber = it },
                                label = { Text("Número com DDD") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth())
                            Button(onClick = {
                                AllowList.add(this@MainActivity, allowNumber)
                                BlockList.remove(this@MainActivity, allowNumber)
                                allowNumber = ""; refresh++
                            }, enabled = allowNumber.any { it.isDigit() }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text("Adicionar aos permitidos")
                            }
                            Spacer(Modifier.height(12.dp))
                            LazyColumn(Modifier.weight(1f)) {
                                items(allowedNumbers, key = { it }) { item ->
                                    NumberRow(item, Icons.Default.CheckCircle, Lime) {
                                        AllowList.remove(this@MainActivity, item); refresh++
                                    }
                                }
                            }
                        }
                        2 -> {
                            Text("BLOQUEIO PERSONALIZADO", color = Danger, fontWeight = FontWeight.Bold)
                            Text("Adicione qualquer número que você não deseja receber. Esta lista tem prioridade sobre os permitidos e contatos.",
                                color = Muted, fontSize = 12.sp)
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(value = blockNumber, onValueChange = { blockNumber = it },
                                label = { Text("Número que deseja bloquear") }, singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                            Button(onClick = {
                                BlockList.add(this@MainActivity, blockNumber)
                                AllowList.remove(this@MainActivity, blockNumber)
                                blockNumber = ""; refresh++
                            }, enabled = blockNumber.any { it.isDigit() },
                                colors = ButtonDefaults.buttonColors(containerColor = Danger, contentColor = Navy),
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                Icon(Icons.Default.Block, null); Spacer(Modifier.width(8.dp)); Text("Bloquear este número")
                            }
                            Spacer(Modifier.height(16.dp))
                            Text("${blockedNumbers.size} números na sua lista de bloqueio", color = Muted, fontSize = 12.sp)
                            LazyColumn(Modifier.weight(1f)) {
                                items(blockedNumbers, key = { it }) { item ->
                                    NumberRow(item, Icons.Default.Block, Danger) {
                                        BlockList.remove(this@MainActivity, item); refresh++
                                    }
                                }
                            }
                        }
                        4 -> SamuraiAssistantScreen(onOpenProtection = { selectedTab = 0 }, onOpenAllowed = { selectedTab = 1 }, onOpenBlocked = { selectedTab = 2 })
                        else -> {
                            HistoryScreen(dao = historyDao, onChanged = {
                                refresh++
                                CloudBackupManager.requestSync(this@MainActivity)
                                scope.launch { blockedCount = historyDao.count() }
                            }, onAllowNumber = {
                                AllowList.add(this@MainActivity, it)
                                BlockList.remove(this@MainActivity, it)
                                refresh++
                            }, onBlockNumber = {
                                BlockList.add(this@MainActivity, it)
                                AllowList.remove(this@MainActivity, it)
                                refresh++
                            })
                        }
                    }
                }
            }
            }
        }
    }

    @Composable
    private fun NumberRow(number: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, onDelete: () -> Unit) {
        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = tint)
            Text(number, color = Color.White, modifier = Modifier.weight(1f).padding(start = 10.dp))
            IconButton(onClick = onDelete) { Icon(Icons.Default.DeleteOutline, null, tint = Muted) }
        }
        HorizontalDivider(color = Panel)
    }

    @Composable
    private fun InfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, tint: Color) {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
            Column(Modifier.padding(start = 12.dp)) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(subtitle, color = Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun XfluxLogoMark(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val inset = size.minDimension * 0.20f
        val start = Offset(inset, inset)
        val end = Offset(size.width - inset, size.height - inset)
        val oppositeStart = Offset(size.width - inset, inset)
        val oppositeEnd = Offset(inset, size.height - inset)
        drawLine(
            color = Mint,
            start = start,
            end = end,
            strokeWidth = size.minDimension * 0.17f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF3B82F6),
            start = oppositeStart,
            end = oppositeEnd,
            strokeWidth = size.minDimension * 0.17f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun RadarShield(active: Boolean, modifier: Modifier = Modifier) {
    val radarTransition = rememberInfiniteTransition(label = "radarTransition")
    val rotation by radarTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (active) 360f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radarRotation"
    )
    val radarColor = if (active) Lime else Danger
    val radarGlow = if (active) Mint else Danger
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension * .43f
            drawCircle(radarColor.copy(alpha = if (active) .10f else .05f), radius = radius * 1.12f, center = center)
            drawCircle(radarColor.copy(alpha = .45f), radius = radius, center = center, style = Stroke(width = 1.5.dp.toPx()))
            drawCircle(radarColor.copy(alpha = .25f), radius = radius * .66f, center = center, style = Stroke(width = 1.dp.toPx()))
            drawCircle(radarColor.copy(alpha = .20f), radius = radius * .33f, center = center, style = Stroke(width = 1.dp.toPx()))
            drawLine(radarColor.copy(alpha = .25f), Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), 1.dp.toPx())
            drawLine(radarColor.copy(alpha = .25f), Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), 1.dp.toPx())
            if (active) {
                rotate(rotation, pivot = center) {
                    drawArc(radarGlow.copy(alpha = .24f), -90f, 105f, true,
                        topLeft = Offset(center.x - radius, center.y - radius), size = Size(radius * 2, radius * 2))
                    drawLine(radarColor, center, Offset(center.x, center.y - radius), 2.dp.toPx())
                }
            } else {
                drawLine(radarColor.copy(alpha = .8f), Offset(center.x, center.y - radius * .72f),
                    Offset(center.x, center.y + radius * .72f), 2.dp.toPx())
            }
            if (active) {
                drawCircle(Lime, radius = 3.dp.toPx(), center = Offset(center.x + radius * .52f, center.y - radius * .34f))
                drawCircle(Mint, radius = 2.5.dp.toPx(), center = Offset(center.x - radius * .58f, center.y + radius * .18f))
            }
        }
        Box(
            Modifier.size(82.dp).background(
                if (active) Color(0xFF104B3B) else Color(0xFF4B2024),
                CircleShape
            ),
            contentAlignment = Alignment.Center
        ) {
            XfluxLogoMark(Modifier.size(48.dp))
        }
    }
}
