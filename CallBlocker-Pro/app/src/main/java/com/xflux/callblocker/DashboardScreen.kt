package com.xflux.callblocker

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val TechBlack = Color(0xFF030811)
private val TechBlue = Color(0xFF168BFF)
private val TechCyan = Color(0xFF00DFFF)
private val TechGold = Color(0xFFD9AC55)
private val TechMuted = Color(0xFFB9C8D9)

@Composable
fun CallBlockerDashboard(
    active: Boolean,
    blockedCount: Int,
    onToggleProtection: () -> Unit,
    onUnknownCalls: () -> Unit,
    onContacts: () -> Unit,
    onDdd: () -> Unit,
    onHistory: () -> Unit,
    onAssistant: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().widthIn(max = 560.dp).align(Alignment.CenterHorizontally)
            .background(TechBlack).verticalScroll(androidx.compose.foundation.rememberScrollState())
            .padding(horizontal = 3.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("CallBlocker ", color = Color.White, fontSize = adaptiveSp(29), fontWeight = FontWeight.ExtraBold)
            Text("Pro", color = TechBlue, fontSize = adaptiveSp(29), fontWeight = FontWeight.ExtraBold)
            Text("Sua linha, suas regras.", color = TechMuted, fontSize = adaptiveSp(15))
        }
        Card(
            modifier = Modifier.fillMaxWidth().border(1.dp, TechCyan.copy(alpha = .75f), RoundedCornerShape(25.dp)),
            shape = RoundedCornerShape(25.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF061321))
        ) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(0.78f), contentAlignment = Alignment.Center) {
                    AnimatedXFluxRadar(active, Modifier.size(104.dp))
                }
                Column(Modifier.weight(1.22f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("GUARDIÃO", color = Color.White, fontSize = adaptiveSp(17), fontWeight = FontWeight.Black)
                    Text("XFLUX", color = TechCyan, fontSize = adaptiveSp(20), fontWeight = FontWeight.Black)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Shield, null, tint = TechCyan, modifier = Modifier.size(23.dp))
                        Spacer(Modifier.width(7.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Proteção", color = Color.White, fontSize = adaptiveSp(13))
                            Text(if (active) "ATIVADA" else "DESATIVADA",
                                color = if (active) TechCyan else Color(0xFFFF7777),
                                fontWeight = FontWeight.Black, fontSize = adaptiveSp(14))
                        }
                        Switch(checked = active, onCheckedChange = { onToggleProtection() },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = TechBlue,
                                uncheckedThumbColor = TechMuted, uncheckedTrackColor = Color(0xFF354252)))
                    }
                    HorizontalDivider(color = TechCyan.copy(alpha = .45f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Block, null, tint = TechCyan)
                        Text("Chamadas bloqueadas", color = Color.White, fontSize = adaptiveSp(11), modifier = Modifier.weight(1f).padding(start = 7.dp))
                        Text("$blockedCount", color = Color.White, fontSize = adaptiveSp(20), fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, null, tint = TechCyan)
                        Text("Último bloqueio", color = Color.White, fontSize = adaptiveSp(11), modifier = Modifier.weight(1f).padding(start = 7.dp))
                        Text("--", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.History, null, tint = TechCyan)
                        Text("Orientação passo a passo", color = Color.White, fontSize = adaptiveSp(11), modifier = Modifier.padding(start = 7.dp))
                    }
                }
            }
        }
        Text("COMO POSSO AJUDAR?", color = TechCyan, fontSize = adaptiveSp(20), fontWeight = FontWeight.Black,
            modifier = Modifier.padding(start = 4.dp, top = 3.dp))
        DashboardAction("Chamadas desconhecidas", Icons.Default.Block, onUnknownCalls)
        DashboardAction("Meus Contatos", Icons.Default.People, onContacts)
        DashboardAction("Bloquear DDD", Icons.Default.LocationOn, onDdd)
        DashboardAction("Histórico", Icons.Default.Checklist, onHistory)
        Row(
            Modifier.fillMaxWidth().height(124.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF071B31), Color(0xFF03101D))))
                .border(1.dp, TechCyan.copy(alpha = .75f), RoundedCornerShape(22.dp))
                .clickable(onClick = onAssistant)
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Converse com o Guardião", color = Color.White, fontWeight = FontWeight.Bold, fontSize = adaptiveSp(14))
                Text("Escreva sua dúvida e receba orientação passo a passo.", color = TechMuted, fontSize = adaptiveSp(11))
                Text("TOQUE PARA COMEÇAR  ›", color = TechCyan, fontWeight = FontWeight.Bold, fontSize = adaptiveSp(11))
            }
            Image(painterResource(R.drawable.samurai_guardian), "Guardião XFLUX",
                Modifier.size(104.dp, 124.dp).align(Alignment.Bottom))
        }
        Text("XFLUX  •  PROTEÇÃO INTELIGENTE", color = TechMuted, fontSize = adaptiveSp(11),
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp))
    }
}

@Composable
private fun DashboardAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 58.dp).clip(RoundedCornerShape(18.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF071B2D), Color(0xFF06111F))))
            .border(1.dp, TechCyan.copy(alpha = .85f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = TechCyan, modifier = Modifier.size(27.dp))
        Text(label, color = Color.White, fontSize = adaptiveSp(15), fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f).padding(start = 15.dp))
        Icon(Icons.Default.ChevronRight, null, tint = TechCyan, modifier = Modifier.size(30.dp))
    }
}

@Composable
private fun AnimatedXFluxRadar(active: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "xfluxRadar")
    val rotation by transition.animateFloat(0f, 360f,
        infiniteRepeatable(tween(4600, easing = LinearEasing), RepeatMode.Restart), label = "radarRotation")
    val pulse by transition.animateFloat(.94f, 1.04f,
        infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "radarPulse")
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension * .44f
            for (i in 0..3) {
                drawCircle(TechCyan.copy(alpha = .13f + i * .08f), r * (1f - i * .17f),
                    c, style = Stroke(width = (1.2f + i * .45f).dp.toPx()))
            }
            rotate(rotation, c) {
                drawArc(Brush.sweepGradient(listOf(Color.Transparent, TechBlue, TechCyan, Color.Transparent)),
                    -38f, 112f, false,
                    topLeft = androidx.compose.ui.geometry.Offset(c.x-r,c.y-r),
                    size = androidx.compose.ui.geometry.Size(r*2,r*2),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
                drawLine(TechCyan.copy(alpha = .8f), c,
                    androidx.compose.ui.geometry.Offset(c.x, c.y-r), 2.dp.toPx(), cap = StrokeCap.Round)
            }
            drawCircle(TechBlue.copy(alpha = .2f), r * .48f * pulse, c)
        }
        Canvas(Modifier.size(72.dp)) {
            val inset = size.minDimension * .19f
            val p1 = androidx.compose.ui.geometry.Offset(inset, inset)
            val p2 = androidx.compose.ui.geometry.Offset(size.width-inset,size.height-inset)
            val p3 = androidx.compose.ui.geometry.Offset(size.width-inset,inset)
            val p4 = androidx.compose.ui.geometry.Offset(inset,size.height-inset)
            val brush = Brush.linearGradient(listOf(TechBlue, TechCyan, TechBlue))
            drawLine(brush,p1,p2,size.minDimension*.2f,StrokeCap.Round)
            drawLine(brush,p3,p4,size.minDimension*.2f,StrokeCap.Round)
        }
    }
}


@Composable
private fun adaptiveSp(size: Int) = (size * (LocalDensity.current.fontScale.coerceAtMost(1.15f) / LocalDensity.current.fontScale)).sp
