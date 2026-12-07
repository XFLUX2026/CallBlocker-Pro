package com.xflux.callblocker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Send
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

private val GuardianBackground = Color(0xFF080C12)
private val GuardianPanel = Color(0xFF151D27)
private val GuardianMint = Color(0xFF22D3B0)
private val GuardianBlue = Color(0xFF3B82F6)
private val GuardianGold = Color(0xFFC9A45C)
private val GuardianMuted = Color(0xFFB5C0CC)

@Composable
fun SamuraiAssistantScreen(
    onOpenProtection: () -> Unit,
    onOpenAllowed: () -> Unit,
    onOpenBlocked: () -> Unit
) {
    val messages = remember {
        mutableStateListOf(
            SamuraiMessage(
                "Sou o Guardião XFLUX. Posso orientar sua proteção, explicar o CallBlocker Pro e ajudar com a privacidade do WhatsApp. O que deseja proteger?",
                false
            )
        )
    }
    var input by remember { mutableStateOf("") }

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GuardianBackground)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = GuardianPanel),
            shape = RoundedCornerShape(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.samurai_guardian),
                    contentDescription = "Guardião Samurai XFLUX",
                    modifier = Modifier.size(64.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "GUARDIÃO XFLUX",
                        color = GuardianMint,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        maxLines = 1
                    )
                    Text(
                        "Assistente de proteção",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        "Orientação passo a passo",
                        color = GuardianMuted,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
                Icon(
                    Icons.Default.Security,
                    contentDescription = "Proteção XFLUX",
                    tint = GuardianGold,
                    modifier = Modifier.size(25.dp)
                )
            }
        }

        Text(
            "CONVERSA COM O GUARDIÃO",
            color = GuardianMint,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            modifier = Modifier.padding(start = 3.dp, top = 2.dp)
        )

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(messages) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (msg.fromUser) Color(0xFF123C55) else GuardianPanel,
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomEnd = if (msg.fromUser) 4.dp else 16.dp,
                            bottomStart = if (msg.fromUser) 16.dp else 4.dp
                        ),
                        modifier = Modifier.widthIn(max = 300.dp)
                    ) {
                        Text(
                            msg.text,
                            color = Color.White,
                            modifier = Modifier.padding(12.dp),
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        Text(
            "ATALHOS RÁPIDOS",
            color = GuardianGold,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            modifier = Modifier.padding(start = 3.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(
                onClick = onOpenProtection,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
            ) { Text("Proteção", fontSize = 10.sp, maxLines = 1) }
            OutlinedButton(
                onClick = onOpenAllowed,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
            ) { Text("Permitidos", fontSize = 10.sp, maxLines = 1) }
            OutlinedButton(
                onClick = onOpenBlocked,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
            ) { Text("Bloqueados", fontSize = 10.sp, maxLines = 1) }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Digite sua dúvida...", fontSize = 12.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(16.dp)
            )
            IconButton(
                onClick = {
                    val question = input.trim()
                    if (question.isNotEmpty()) {
                        messages.add(SamuraiMessage(question, true))
                        messages.add(SamuraiMessage(answer(question), false))
                        input = ""
                    }
                },
                enabled = input.isNotBlank()
            ) {
                Icon(Icons.Default.Send, "Enviar pergunta", tint = GuardianMint)
            }
        }

        Text(
            "O Guardião orienta. As alterações de privacidade são feitas por você no próprio WhatsApp.",
            color = GuardianMuted,
            fontSize = 9.sp,
            lineHeight = 12.sp,
            modifier = Modifier.padding(horizontal = 3.dp)
        )
    }
}
