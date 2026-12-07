package com.xflux.callblocker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class SamuraiMessage(val text: String, val fromUser: Boolean)

private val SamuraiBg = Color(0xFF080D13)
private val SamuraiPanel = Color(0xFF141E29)
private val SamuraiMint = Color(0xFF28D7B4)
private val SamuraiBlue = Color(0xFF4C8DFF)
private val SamuraiGold = Color(0xFFC9A45C)
private val SamuraiMuted = Color(0xFFAAB7C5)

@Composable
fun SamuraiAssistantScreen(
    onOpenProtection: () -> Unit,
    onOpenAllowed: () -> Unit,
    onOpenBlocked: () -> Unit
) {
    val messages = remember {
        mutableStateListOf(SamuraiMessage(
            "Olá. Sou o Guardião XFLUX. Posso orientar você a configurar a proteção de chamadas e reforçar sua segurança digital. Escolha um assunto ou escreva sua dúvida.",
            false
        ))
    }
    var input by remember { mutableStateOf("") }

    fun answer(question: String): String {
        val q = question.lowercase().trim()
        return when {
            listOf("whatsapp", "foto", "visto", "recado", "status", "online", "privacidade").any { it in q } ->
                "Para ajustar sua privacidade no WhatsApp, abra: Configurações > Privacidade. Ali você controla visto por último e online, foto do perfil, recado, status e confirmação de leitura. Escolha Meus contatos ou Ninguém conforme preferir. Eu mostro o caminho; a alteração é feita dentro do WhatsApp."
            listOf("grupo", "grupos", "adicionar").any { it in q } ->
                "No WhatsApp, entre em Configurações > Privacidade > Grupos. Selecione quem pode adicionar você. Para reduzir convites indesejados, escolha Meus contatos ou Meus contatos, exceto…"
            listOf("chamada", "ligação", "ligacoes", "ligações", "desconhecido", "silenciar").any { it in q } ->
                "Para silenciar chamadas desconhecidas no WhatsApp: abra Configurações > Privacidade > Chamadas e ative Silenciar números desconhecidos. Isso não bloqueia ligações comuns da rede telefônica; essas são controladas pelo CallBlocker Pro."
            listOf("duas etapas", "verificação", "senha", "pin", "conta").any { it in q } ->
                "Ative a confirmação em duas etapas no WhatsApp: Configurações > Conta > Confirmação em duas etapas. Crie um PIN que só você conheça e cadastre um e-mail de recuperação. Nunca compartilhe códigos recebidos por SMS."
            listOf("golpe", "suspeito", "spam", "denunciar", "fraude", "phishing").any { it in q } ->
                "Se receber mensagem suspeita: não abra links, não envie dinheiro nem códigos. Abra os dados da conversa, toque em Bloquear e, quando apropriado, Denunciar. Se alguém se passar por conhecido, confirme por outro canal."
            listOf("permitido", "contato", "liberado", "ddd").any { it in q } ->
                "Abra o menu ☰ e entre em Permitidos. Você pode liberar números específicos e DDDs inteiros. Um DDD liberado permite chamadas daquela região mesmo de números que não estão salvos."
            listOf("bloqueio", "bloquear", "número", "numero").any { it in q } ->
                "Abra o menu ☰ > Bloqueados. Digite o número com DDD e adicione à lista. O bloqueio manual tem prioridade sobre contatos e números permitidos."
            listOf("proteção", "protecao", "ativar", "desativar", "radar").any { it in q } ->
                "Na tela Proteção você ativa ou pausa o filtro. Para funcionar, o Android precisa manter o CallBlocker Pro como aplicativo de triagem de chamadas. Se o sistema retirar essa função, será necessário autorizá-la novamente."
            listOf("backup", "restaurar", "nuvem", "drive", "onedrive").any { it in q } ->
                "Abra o menu ☰ e escolha Backup e restauração. Selecione um arquivo em um provedor compatível, como Google Drive ou OneDrive. Para sincronizar automaticamente, o provedor precisa conceder permissão de gravação persistente."
            else ->
                "Ainda não identifiquei exatamente o que você precisa. Posso orientar sobre proteção de chamadas, números permitidos, DDD, bloqueio manual, backup ou privacidade do WhatsApp. Diga, por exemplo: “Como silencio chamadas desconhecidas no WhatsApp?”"
        }
    }

    fun sendQuestion(question: String) {
        val q = question.trim()
        if (q.isNotEmpty()) {
            messages.add(SamuraiMessage(q, true))
            messages.add(SamuraiMessage(answer(q), false))
            input = ""
        }
    }

    Column(Modifier.fillMaxSize().background(SamuraiBg).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Surface(
            color = SamuraiPanel,
            shape = RoundedCornerShape(22.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF263747))
        ) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.samurai_guardian),
                    contentDescription = "Avatar Guardião XFLUX",
                    modifier = Modifier.size(76.dp).background(Color(0xFF0A131D), CircleShape).padding(3.dp)
                )
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text("GUARDIÃO XFLUX", color = SamuraiMint, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.4.sp, fontSize = 15.sp)
                    Text("Protetor digital", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("Orientação passo a passo", color = SamuraiMuted, fontSize = 12.sp)
                }
                Surface(color = Color(0xFF173C38), shape = CircleShape) {
                    Icon(Icons.Default.Shield, null, tint = SamuraiMint, modifier = Modifier.padding(9.dp).size(20.dp))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("COMO POSSO AJUDAR?", color = SamuraiGold, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.sp)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(listOf("Chamadas desconhecidas", "Privacidade WhatsApp", "Bloquear número", "Backup e restauração")) { suggestion ->
                SuggestionChip(
                    onClick = { sendQuestion(suggestion) },
                    label = { Text(suggestion, fontSize = 11.sp) },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = Color(0xFF172633),
                        labelColor = SamuraiMint
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2B4855))
                )
            }
        }
        HorizontalDivider(color = Color(0xFF263342))
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            items(messages) { msg ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start,
                    verticalAlignment = Alignment.Bottom
                ) {
                    if (!msg.fromUser) {
                        Image(
                            painter = painterResource(R.drawable.samurai_guardian),
                            contentDescription = null,
                            modifier = Modifier.size(28.dp).background(Color(0xFF0F2B2A), CircleShape).padding(2.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                    }
                    Surface(
                        color = if (msg.fromUser) Color(0xFF123F3B) else SamuraiPanel,
                        shape = RoundedCornerShape(
                            topStart = 18.dp, topEnd = 18.dp,
                            bottomStart = if (msg.fromUser) 18.dp else 5.dp,
                            bottomEnd = if (msg.fromUser) 5.dp else 18.dp
                        ),
                        border = if (msg.fromUser) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF263747)),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Text(
                            msg.text,
                            color = Color(0xFFF1F5F9),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        }
        Surface(color = SamuraiPanel, shape = RoundedCornerShape(22.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2B3B4A))) {
            Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.TextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Escreva sua dúvida...", color = SamuraiMuted, fontSize = 13.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = SamuraiMint
                    )
                )
                IconButton(
                    onClick = { sendQuestion(input) },
                    enabled = input.isNotBlank(),
                    modifier = Modifier.background(if (input.isNotBlank()) SamuraiMint else Color(0xFF263342), CircleShape)
                ) {
                    Icon(Icons.Default.Send, "Enviar pergunta", tint = if (input.isNotBlank()) SamuraiBg else SamuraiMuted)
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onOpenProtection, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 6.dp)) {
                Text("Proteção", fontSize = 11.sp, maxLines = 1)
            }
            OutlinedButton(onClick = onOpenAllowed, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 6.dp)) {
                Text("Permitidos", fontSize = 11.sp, maxLines = 1)
            }
            OutlinedButton(onClick = onOpenBlocked, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 6.dp)) {
                Text("Bloqueados", fontSize = 11.sp, maxLines = 1)
            }
        }
        Text(
            "O Guardião orienta; ações no WhatsApp são feitas no próprio aplicativo.",
            color = Color(0xFF7F91A3), fontSize = 10.sp, modifier = Modifier.padding(top = 7.dp)
        )
    }
}
