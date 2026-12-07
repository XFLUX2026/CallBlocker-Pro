package com.xflux.callblocker

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import android.util.Base64
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.withTimeout

private data class SamuraiMessage(val text: String, val fromUser: Boolean)

private object GuardianKeyStore {
    private const val PREFS = "guardian_secure_settings"
    private const val ALIAS = "xflux_guardian_gemini_key"

    private fun secretKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = store.getKey(ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    fun save(context: Context, value: String) {
        if (value.isBlank()) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove("key").apply()
            return
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(value.trim().toByteArray(Charsets.UTF_8))
        val packed = cipher.iv + encrypted
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("key", Base64.encodeToString(packed, Base64.NO_WRAP)).apply()
    }

    fun read(context: Context): String? = runCatching {
        val packed = Base64.decode(
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("key", null),
            Base64.NO_WRAP
        )
        val iv = packed.copyOfRange(0, 12)
        val data = packed.copyOfRange(12, packed.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(data), Charsets.UTF_8)
    }.getOrNull()
}

private suspend fun askGemini(apiKey: String, history: List<SamuraiMessage>): String =
    withContext(Dispatchers.IO) {
        withTimeout(35_000) {
            val prompt = buildString {
                append(
                    "Você é o Guardião XFLUX, assistente de segurança digital integrado ao CallBlocker Pro. " +
                    "Responda sempre em português brasileiro, com clareza, empatia e passos numerados quando útil. " +
                    "Ajude com proteção contra chamadas indesejadas, configuração do CallBlocker, privacidade e segurança do WhatsApp, " +
                    "golpes e segurança digital. Não afirme que alterou configurações no telefone ou WhatsApp: apenas oriente. " +
                    "Não invente menus ou recursos; quando a versão do app/WhatsApp puder variar, avise. " +
                    "Para suspeita de golpe, recomende não compartilhar códigos, senhas ou dados bancários. " +
                    "Se não souber, admita e indique como confirmar. Seja objetivo.\n\nHistórico recente:\n"
                )
                history.takeLast(12).forEach {
                    append(if (it.fromUser) "Usuário: " else "Guardião: ")
                    append(it.text.take(1800))
                    append("\n")
                }
            }
            val body = JSONObject().put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", prompt))
                    )
                )
            ).put(
                "generationConfig",
                JSONObject().put("temperature", 0.35).put("maxOutputTokens", 700)
            )
            val connection = (URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent").openConnection() as HttpURLConnection)
            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = 12_000
                connection.readTimeout = 25_000
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.setRequestProperty("x-goog-api-key", apiKey)
                connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val response = stream.bufferedReader().use { it.readText() }
                if (status !in 200..299) {
                    val detail = runCatching { JSONObject(response).optJSONObject("error")?.optString("message") }.getOrNull()
                    throw IllegalStateException(
                        when (status) {
                            400, 403 -> "A chave da IA foi recusada. Confira a chave e se a API Gemini está habilitada."
                            429 -> "O serviço de IA atingiu o limite de uso. Aguarde um pouco e tente novamente."
                            else -> detail?.takeIf { it.isNotBlank() } ?: "Falha ao consultar a IA (HTTP $status)."
                        }
                    )
                }
                val root = JSONObject(response)
                val parts = root.optJSONArray("candidates")?.optJSONObject(0)
                    ?.optJSONObject("content")?.optJSONArray("parts")
                val answer = buildString {
                    if (parts != null) for (i in 0 until parts.length()) {
                        append(parts.optJSONObject(i)?.optString("text").orEmpty())
                    }
                }.trim()
                answer.ifBlank { "Não consegui formular uma resposta. Tente perguntar de outra maneira." }
            } finally {
                connection.disconnect()
            }
        }
    }

@Composable
fun SamuraiAssistantScreen(
    onOpenProtection: () -> Unit,
    onOpenAllowed: () -> Unit,
    onOpenBlocked: () -> Unit
) {
    val context = LocalContext.current
    val messages = remember {
        mutableStateListOf(
            SamuraiMessage(
                "Sou o Guardião XFLUX. Agora posso conversar usando inteligência artificial. Configure sua chave Gemini nas opções para ativar as respostas inteligentes. Também posso orientar sobre proteção de chamadas, WhatsApp e segurança digital.",
                false
            )
        )
    }
    var input by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf(GuardianKeyStore.read(context).orEmpty()) }
    var showSettings by remember { mutableStateOf(false) }
    var keyDraft by remember { mutableStateOf(apiKey) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Inteligência do Guardião") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Para ativar a IA, informe uma chave da API Gemini do Google. A chave fica criptografada neste aparelho e as perguntas são enviadas ao Google para gerar respostas. O uso pode estar sujeito aos limites e custos da sua conta Google AI.")
                    OutlinedTextField(
                        value = keyDraft,
                        onValueChange = { keyDraft = it },
                        label = { Text("Chave da API Gemini") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(onClick = { keyDraft = ""; apiKey = ""; GuardianKeyStore.save(context, "") }) {
                        Text("Apagar chave salva")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    GuardianKeyStore.save(context, keyDraft)
                    apiKey = keyDraft.trim()
                    showSettings = false
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { showSettings = false }) { Text("Cancelar") } }
        )
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF080C12)).padding(14.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF151D27)), shape = RoundedCornerShape(22.dp)) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.samurai_guardian),
                    contentDescription = "Guardião Samurai XFLUX",
                    modifier = Modifier.size(82.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("GUARDIÃO XFLUX", color = Color(0xFF22D3B0), fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                    Text("Assistente de proteção", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(if (apiKey.isNotBlank()) "IA conectada • Gemini" else "Configure a IA para conversar", color = if (apiKey.isNotBlank()) Color(0xFF22D3B0) else Color(0xFFB5C0CC), fontSize = 11.sp)
                }
                IconButton(onClick = { keyDraft = apiKey; showSettings = true }) {
                    Icon(Icons.Default.Settings, "Configurar inteligência", tint = Color(0xFFC9A45C))
                }
                Icon(Icons.Default.Security, null, tint = Color(0xFFC9A45C))
            }
        }
        GuardianSetupPanel(context = context, onOpenProtection = onOpenProtection, onOpenAllowed = onOpenAllowed, onOpenBlocked = onOpenBlocked, onActivateAi = { keyDraft = apiKey; showSettings = true }, aiEnabled = apiKey.isNotBlank())
        Text("CONVERSA COM O GUARDIÃO", color = Color(0xFFC9A45C), fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 6.dp)
        ) {
            items(messages) { msg ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start) {
                    Surface(
                        color = if (msg.fromUser) Color(0xFF17483F) else Color(0xFF151D27),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Text(msg.text, color = Color.White, modifier = Modifier.padding(12.dp), fontSize = 13.sp)
                    }
                }
            }
            if (loading) {
                item {
                    Surface(color = Color(0xFF151D27), shape = RoundedCornerShape(16.dp)) {
                        Text("O Guardião está analisando sua pergunta…", color = Color(0xFF22D3B0), modifier = Modifier.padding(12.dp), fontSize = 13.sp)
                    }
                }
            }
        }
        Text("ATALHOS", color = Color(0xFFC9A45C), fontWeight = FontWeight.Bold, fontSize = 11.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = onOpenProtection, modifier = Modifier.weight(1f), contentPadding = PaddingValues(4.dp)) { Text("Proteção", fontSize = 11.sp) }
            OutlinedButton(onClick = onOpenAllowed, modifier = Modifier.weight(1f), contentPadding = PaddingValues(4.dp)) { Text("Permitidos", fontSize = 11.sp) }
            OutlinedButton(onClick = onOpenBlocked, modifier = Modifier.weight(1f), contentPadding = PaddingValues(4.dp)) { Text("Bloqueados", fontSize = 11.sp) }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Digite sua dúvida...") },
                singleLine = true,
                enabled = !loading,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(18.dp)
            )
            IconButton(
                enabled = input.isNotBlank() && !loading,
                onClick = {
                    val question = input.trim()
                    if (question.isNotEmpty()) {
                        messages.add(SamuraiMessage(question, true))
                        input = ""
                        if (apiKey.isBlank()) {
                            messages.add(SamuraiMessage("Para responder com inteligência artificial, toque na engrenagem acima e configure uma chave da API Gemini. Sem essa chave, não vou fingir que uma resposta automática é uma IA.", false))
                        } else {
                            loading = true
                            scope.launch {
                                try {
                                    val response = askGemini(apiKey, messages.toList())
                                    messages.add(SamuraiMessage(response, false))
                                } catch (error: Exception) {
                                    val reason = error.message ?: "Não foi possível conectar ao serviço de IA."
                                    messages.add(SamuraiMessage("$reason Verifique sua conexão e tente novamente.", false))
                                } finally {
                                    loading = false
                                }
                            }
                        }
                    }
                }
            ) {
                Icon(Icons.Default.Send, "Enviar pergunta", tint = Color(0xFF22D3B0))
            }
        }
        Text(
            "O Guardião orienta. Ele não altera configurações do WhatsApp por você.",
            color = Color(0xFF8493A3), fontSize = 10.sp, modifier = Modifier.padding(top = 5.dp)
        )
    }
}


@Composable
private fun GuardianSetupPanel(
    context: Context,
    onOpenProtection: () -> Unit,
    onOpenAllowed: () -> Unit,
    onOpenBlocked: () -> Unit,
    onActivateAi: () -> Unit,
    aiEnabled: Boolean
) {
    var completed by remember {
        mutableStateOf(context.getSharedPreferences("guardian_onboarding", Context.MODE_PRIVATE)
            .getBoolean("completed", false))
    }
    var refresh by remember { mutableIntStateOf(0) }
    val protectionEnabled = remember(refresh) { ProtectionSettings.isEnabled(context) }
    val allowedCount = remember(refresh) { AllowList.manual(context).size }
    val blockedCount = remember(refresh) { BlockList.all(context).size }
    val dddCount = remember(refresh) { DddAllowList.all(context).size }
    val contactsGranted = remember(refresh) {
        context.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF101A24)),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 8.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text(if (completed) "SEU PAINEL DE CONFIGURAÇÃO" else "BEM-VINDO AO XFLUX",
                color = Color(0xFFC9A45C), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            Text(
                if (completed) "Confira o que já está configurado. Você pode alterar tudo quando quiser."
                else "Vamos preparar sua proteção? Toque em cada opção para configurar. No final, o Guardião fará um resumo.",
                color = Color.White, fontSize = 12.sp
            )
            GuardianSetupRow("Proteção de chamadas",
                if (protectionEnabled) "Ativação local ligada — confirme também a função de filtro de chamadas do Android."
                else "Ainda desativada", protectionEnabled, "Abrir", onOpenProtection)
            GuardianSetupRow("Contatos permitidos",
                if (contactsGranted) "Acesso aos contatos autorizado; ${allowedCount} número(s) manual(is)."
                else "Acesso aos contatos não autorizado; ${allowedCount} número(s) manual(is).",
                contactsGranted || allowedCount > 0, "Configurar", onOpenAllowed)
            GuardianSetupRow("Números bloqueados", "${blockedCount} número(s) bloqueado(s) manualmente.",
                blockedCount > 0, "Configurar", onOpenBlocked)
            GuardianSetupRow("Liberação por DDD",
                if (dddCount > 0) "${dddCount} DDD(s) liberado(s)." else "Nenhum DDD liberado ainda.",
                dddCount > 0, "Configurar", onOpenAllowed)
            OutlinedButton(onClick = {
                completed = true
                context.getSharedPreferences("guardian_onboarding", Context.MODE_PRIVATE)
                    .edit().putBoolean("completed", true).apply()
                refresh++
            }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.CheckCircle, null)
                Spacer(Modifier.width(7.dp))
                Text(if (completed) "Atualizar meu resumo" else "Concluir e ver meu resumo")
            }
            Text(
                if (aiEnabled) "Inteligência artificial ativada. Você pode conversar com o Guardião Gemini."
                else "O modo básico funciona sem chave. A inteligência artificial é opcional e pode ser ativada agora ou depois.",
                color = if (aiEnabled) Color(0xFF22D3B0) else Color(0xFFB5C0CC), fontSize = 11.sp
            )
            OutlinedButton(onClick = onActivateAi, modifier = Modifier.fillMaxWidth()) {
                Text(if (aiEnabled) "Configurar inteligência artificial" else "Ativar IA opcional")
            }
            if (completed) {
                TextButton(onClick = {
                    completed = false
                    context.getSharedPreferences("guardian_onboarding", Context.MODE_PRIVATE)
                        .edit().putBoolean("completed", false).apply()
                }) { Text("Refazer configuração guiada") }
            }
        }
    }
}

@Composable
private fun GuardianSetupRow(
    title: String,
    detail: String,
    done: Boolean,
    action: String,
    onClick: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(if (done) Icons.Default.CheckCircle else Icons.Default.Info, contentDescription = null,
            tint = if (done) Color(0xFF22D3B0) else Color(0xFFC9A45C))
        Column(Modifier.weight(1f).padding(horizontal = 9.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Text(detail, color = Color(0xFFB5C0CC), fontSize = 10.sp)
        }
        TextButton(onClick = onClick) { Text(action, fontSize = 11.sp) }
    }
}
