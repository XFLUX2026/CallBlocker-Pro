# CallBlocker Pro — XFLUX

Aplicativo Android nativo em Kotlin e Jetpack Compose para filtragem de chamadas recebidas.

## Recursos

- Contatos da agenda podem ser autorizados quando o usuário concede a permissão de contatos.
- Lista de números permitidos e lista de bloqueio manual.
- Bloqueio automático de números que não estejam autorizados.
- Liberação de todos os números de DDDs escolhidos pelo usuário; bloqueios manuais têm prioridade.
- Histórico local de chamadas bloqueadas, com data, hora e motivo.
- Proteção pode ser ativada ou desativada na tela principal.
- O Android precisa manter o CallBlocker Pro como filtro de chamadas para que o bloqueio funcione.
- Não mantém serviço permanente nem notificação persistente.

## Versão 2.5.1

- Identidade visual XFLUX com escudo e marca X.
- Guardião Samurai XFLUX na tela do assistente.
- Assistente orientativo local para dúvidas sobre o app e configurações de privacidade do WhatsApp. Ele não altera configurações internas do WhatsApp.
- Backup versionado de listas, DDDs, estado da proteção e histórico Room.
- Restauração que mescla dados e ignora registros de histórico duplicados.
- Sincronização automática em segundo plano com WorkManager para continuar mesmo após fechar a tela.
- O usuário escolhe um arquivo em um provedor Android compatível, como Google Drive ou OneDrive. A permissão persistente de gravação precisa ser concedida pelo provedor; se um arquivo escolhido para restauração for somente leitura, a restauração ainda funciona e o usuário pode conectar outro arquivo para os próximos backups.

## Requisitos

- Android 10 (API 29) ou superior.
- SDK 35 e JDK 17 para compilar.
- A função de filtro de chamadas e as permissões de contatos são concedidas pelo próprio Android, mediante ação do usuário.

## Observações

O histórico legado é importado uma única vez na primeira abertura da versão com Room. A validação final das chamadas, permissões e backup deve ser feita em aparelho real antes da publicação na Google Play.
