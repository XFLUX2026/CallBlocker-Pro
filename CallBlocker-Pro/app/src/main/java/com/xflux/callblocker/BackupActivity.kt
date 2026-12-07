package com.xflux.callblocker

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private val BackupNavy = Color(0xFF061D24)
private val BackupPanel = Color(0xFF0D3038)
private val BackupMint = Color(0xFF22D3B0)
private val BackupMuted = Color(0xFFB8CBCD)

class BackupActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = BackupMint, background = BackupNavy, surface = BackupPanel)) {
                val scope = rememberCoroutineScope()
                var status by remember { mutableStateOf("Conecte o Google Drive, OneDrive ou outro provedor de arquivos para manter uma cópia atualizada na nuvem.") }
                var working by remember { mutableStateOf(false) }
                var pendingRestore by remember { mutableStateOf<Uri?>(null) }
                var cloudConnected by remember { mutableStateOf(CloudBackupManager.isConnected(this@BackupActivity)) }

                val createCloudBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
                    if (uri != null) scope.launch {
                        working = true
                        status = "Conectando o arquivo e criando o primeiro backup..."
                        try {
                            CloudBackupManager.connect(this@BackupActivity, uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                            val count = CloudBackupManager.sync(this@BackupActivity)
                            cloudConnected = true
                            status = "Arquivo conectado. Backup inicial concluído; ${count ?: 0} registros do histórico salvos."
                        } catch (error: Exception) {
                            status = "Não foi possível conectar o arquivo: ${error.localizedMessage ?: "erro desconhecido"}"
                        } finally { working = false }
                    }
                }

                val chooseCloudBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                    if (uri != null) pendingRestore = uri
                }

                val createLocalBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
                    if (uri != null) scope.launch {
                        working = true
                        status = "Criando cópia manual..."
                        try {
                            val output = contentResolver.openOutputStream(uri) ?: error("Não foi possível criar o arquivo.")
                            val count = output.use { BackupManager.export(this@BackupActivity, it) }
                            status = "Backup concluído. $count registros do histórico incluídos."
                        } catch (error: Exception) {
                            status = "Falha ao criar backup: ${error.localizedMessage ?: "erro desconhecido"}"
                        } finally { working = false }
                    }
                }

                LaunchedEffect(Unit) {
                    if (cloudConnected) {
                        runCatching {
                            val count = CloudBackupManager.sync(this@BackupActivity)
                            status = "Sincronização automática concluída. ${count ?: 0} registros do histórico salvos."
                        }.onFailure {
                            status = "Não foi possível atualizar a cópia na nuvem. Reconecte o arquivo do Drive."
                        }
                    }
                }

                Column(Modifier.fillMaxSize().background(BackupNavy).padding(20.dp), horizontalAlignment = Alignment.Start) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { finish() }) { Icon(Icons.Default.ArrowBack, "Voltar", tint = Color.White) }
                        Text("Backup e restauração", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    }
                    Spacer(Modifier.height(20.dp))
                    Card(colors = CardDefaults.cardColors(containerColor = BackupPanel), shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.padding(18.dp)) {
                            Text("Backup automático na nuvem", color = BackupMint, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            Text("Escolha um arquivo no Google Drive, OneDrive ou outro provedor disponível no Android. O CallBlocker Pro atualizará essa cópia quando números, DDDs, proteção ou histórico forem alterados.", color = Color.White)
                            Spacer(Modifier.height(8.dp))
                            Text(if (cloudConnected) "Arquivo de nuvem conectado neste aparelho." else "Ainda não há arquivo de nuvem conectado.",
                                color = if (cloudConnected) BackupMint else BackupMuted)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = { createCloudBackup.launch("CallBlockerPro-backup.json") }, enabled = !working, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Cloud, null); Spacer(Modifier.width(8.dp))
                        Text(if (cloudConnected) "Trocar arquivo na nuvem" else "Conectar armazenamento na nuvem")
                    }
                    OutlinedButton(onClick = {
                        scope.launch {
                            working = true
                            status = "Sincronizando com a nuvem..."
                            try {
                                val count = CloudBackupManager.sync(this@BackupActivity) ?: error("Conecte primeiro um arquivo de backup na nuvem.")
                                status = "Sincronização concluída. $count registros do histórico salvos."
                            } catch (error: Exception) {
                                status = "Falha na sincronização: ${error.localizedMessage ?: "erro desconhecido"}"
                            } finally { working = false }
                        }
                    }, enabled = !working && cloudConnected, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.CloudSync, null); Spacer(Modifier.width(8.dp)); Text("Sincronizar agora")
                    }
                    OutlinedButton(onClick = { chooseCloudBackup.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        enabled = !working, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.CloudDownload, null); Spacer(Modifier.width(8.dp)); Text("Restaurar da nuvem")
                    }
                    Spacer(Modifier.height(18.dp))
                    HorizontalDivider(color = BackupPanel)
                    Spacer(Modifier.height(12.dp))
                    Text("Backup em arquivo", color = BackupMint, style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(onClick = { createLocalBackup.launch("CallBlockerPro-backup.json") },
                        enabled = !working, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Save, null); Spacer(Modifier.width(8.dp)); Text("Criar backup manual")
                    }
                    if (working) LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(status, color = BackupMuted, modifier = Modifier.padding(top = 10.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Depois de reinstalar o app, escolha Restaurar da nuvem e selecione o arquivo salvo. A permissão de acesso ao arquivo precisa ser concedida novamente após a reinstalação. As alterações são colocadas em uma fila de sincronização em segundo plano, que continua mesmo se você fechar a tela.",
                        color = BackupMuted, style = MaterialTheme.typography.bodySmall)
                }

                pendingRestore?.let { uri ->
                    AlertDialog(
                        onDismissRequest = { pendingRestore = null },
                        title = { Text("Restaurar backup da nuvem?") },
                        text = { Text("Os dados do arquivo serão mesclados com os dados atuais. Registros duplicados serão ignorados. O arquivo escolhido ficará conectado para as próximas sincronizações.") },
                        confirmButton = {
                            TextButton(onClick = {
                                pendingRestore = null
                                scope.launch {
                                    working = true
                                    status = "Validando e restaurando backup..."
                                    try {
                                        val result = CloudBackupManager.restoreAndConnect(this@BackupActivity, uri,
                                            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                                        cloudConnected = result.connectedForSync
                                        status = if (result.connectedForSync) {
                                            "Restauração concluída. ${result.importedRows} novos registros importados e backup automático conectado."
                                        } else {
                                            "Restauração concluída. ${result.importedRows} novos registros importados. Para continuar o backup automático, conecte um arquivo com permissão de gravação."
                                        }
                                    } catch (error: Exception) {
                                        status = "Backup não restaurado: ${error.localizedMessage ?: "arquivo inválido"}"
                                    } finally { working = false }
                                }
                            }) { Text("Restaurar") }
                        },
                        dismissButton = { TextButton(onClick = { pendingRestore = null }) { Text("Cancelar") } }
                    )
                }
            }
        }
    }
}
