package com.xflux.callblocker

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class SamuraiMessage(val text: String, val fromUser: Boolean)

@Composable
fun SamuraiAssistantScreen(
    onOpenProtection: () -> Unit,
    onOpenAllowed: () -> Unit,
    onOpenBlocked: () -> Unit
) {
    val messages = remember {
        mutableStateListOf(SamuraiMessage(
            "Sou o Guardião XFLUX. Posso orientar sua proteção, explicar o CallBlocker Pro e ajudar com a privacidade do WhatsApp. O que deseja proteger?",
            false
        ))
    }
    var input by remember { mutableStateOf("") }
    var entered by remember { mutableStateOf(false) }
    var responsePulse by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { entered = true }
    val entranceScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.72f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "guardianEntrance"
    )
    val entranceAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(650),
        label = "guardianFade"
    )
    val idleMotion = rememberInfiniteTransition(label = "guardianIdle")
    val breathing by idleMotion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Reverse),
        label = "guardianBreathing"
    )
    val responseScale by animateFloatAsState(
        targetValue = if (responsePulse % 2 == 0) 1f else 1.10f,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "guardianResponse"
    )

    fun answer(question: String): String {
        val q = question.lowercase()
        return when {
            listOf("foto", "visto", "recado", "privacidade", "status", "online").any { it in q } ->
                "No WhatsApp, abra Configurações > Privacidade. Ajuste Visto por último e online, Foto do perfil, Recado e Status. Você pode escolher Meus contatos ou Ninguém. Eu ensino o caminho, mas a alteração é feita por você no WhatsApp."
            listOf("grupo", "grupos").any { it in q } ->
                "No WhatsApp: Configurações > Privacidade > Grupos. Escolha quem pode adicionar você. A opção Meus contatos reduz convites indesejados."
            listOf("chamada", "ligação", "ligacoes", "ligações").any { it in q } ->
                "Para silenciar chamadas desconhecidas no WhatsApp: Configurações > Privacidade > Chamadas > Silenciar números desconhecidos. Isso é separado do bloqueio de chamadas telefônicas feito pelo CallBlocker Pro."
            listOf("duas etapas", "verificação", "senha", "conta").any { it in q } ->
                "Ative a confirmação em duas etapas: WhatsApp > Configurações > Conta > Confirmação em duas etapas. Crie um PIN exclusivo e adicione um e-mail de recuperação."
            listOf("golpe", "suspeito", "spam", "denunciar", "bloquear").any { it in q } ->
                "Abra a conversa, toque no nome ou número e escolha Bloquear. Se for golpe ou spam, use também Denunciar. Nunca compartilhe códigos de confirmação."
            listOf("permitido", "contato", "liberado").any { it in q } ->
                "Na aba Permitidos você gerencia números autorizados a ligar. Use o atalho abaixo para abrir essa lista."
            listOf("bloqueio", "número").any { it in q } ->
                "Na aba Bloqueados você adiciona números manualmente. O bloqueio telefônico é separado do bloqueio de contatos dentro do WhatsApp."
            listOf("proteção", "ativar", "desativar", "radar").any { it in q } ->
                "Na tela Proteção você liga ou desliga o filtro de chamadas. O Android precisa manter o CallBlocker Pro como filtro de chamadas para que ele funcione."
            else ->
                "Posso ajudar com privacidade do WhatsApp, chamadas desconhecidas, grupos, confirmação em duas etapas, golpes ou listas de chamadas. Diga qual dessas situações deseja resolver."
        }
    }

    Column(Modifier.fillMaxSize().widthIn(max = 560.dp).background(Color(0xFF030811)).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF061321)), shape = RoundedCornerShape(22.dp)) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.samurai_guardian),
                    contentDescription = "Guardião Samurai XFLUX",
                    modifier = Modifier
                        .size(76.dp)
                        .graphicsLayer {
                            alpha = entranceAlpha
                            scaleX = entranceScale * responseScale
                            scaleY = entranceScale * responseScale * (1f + breathing * 0.018f)
                            translationY = (1f - entranceScale) * 24f - breathing * 2.5f
                            rotationZ = if (responsePulse % 2 == 0) 0f else -2.5f
                        }
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("GUARDIÃO XFLUX", color = Color(0xFF00DFFF), fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                    Text("Assistente de proteção", color = Color.White, fontWeight = FontWeight.Bold, fontSize = adaptiveSp(17))
                    Text("Orientação passo a passo", color = Color(0xFFB5C0CC), fontSize = adaptiveSp(12))
                }
                Icon(Icons.Default.Security, null, tint = Color(0xFF00DFFF))
            }
        }
        Text("CONVERSA COM O GUARDIÃO", color = Color(0xFF00DFFF), fontWeight = FontWeight.Bold, fontSize = adaptiveSp(12), modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 6.dp)) {
            items(messages) { msg ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start) {
                    Surface(color = if (msg.fromUser) Color(0xFF073C65) else Color(0xFF071827), shape = RoundedCornerShape(16.dp), modifier = Modifier.widthIn(max = 310.dp)) {
                        Text(msg.text, color = Color.White, modifier = Modifier.padding(12.dp), fontSize = adaptiveSp(13))
                    }
                }
            }
        }
        Text("ATALHOS", color = Color(0xFFC9A45C), fontWeight = FontWeight.Bold, fontSize = adaptiveSp(11))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = onOpenProtection, modifier = Modifier.weight(1f), contentPadding = PaddingValues(4.dp)) { Text("Proteção", fontSize = adaptiveSp(11)) }
            OutlinedButton(onClick = onOpenAllowed, modifier = Modifier.weight(1f), contentPadding = PaddingValues(4.dp)) { Text("Permitidos", fontSize = adaptiveSp(11)) }
            OutlinedButton(onClick = onOpenBlocked, modifier = Modifier.weight(1f), contentPadding = PaddingValues(4.dp)) { Text("Bloqueados", fontSize = adaptiveSp(11)) }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f), placeholder = { Text("Digite sua dúvida...") }, singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences), shape = RoundedCornerShape(18.dp))
            IconButton(onClick = {
                val q = input.trim()
                if (q.isNotEmpty()) {
                    messages.add(SamuraiMessage(q, true))
                    messages.add(SamuraiMessage(answer(q), false))
                    responsePulse++
                    input = ""
                }
            }, enabled = input.isNotBlank()) {
                Icon(Icons.Default.Send, "Enviar pergunta", tint = Color(0xFF00E5FF))
            }
        }
        Text("O Guardião orienta. As configurações do WhatsApp são alteradas por você no próprio aplicativo.", color = Color(0xFF8493A3), fontSize = adaptiveSp(10), modifier = Modifier.padding(top = 5.dp))
    }
}


@Composable
private fun adaptiveSp(size: Int) = (size * (LocalDensity.current.fontScale.coerceAtMost(1.15f) / LocalDensity.current.fontScale)).sp
