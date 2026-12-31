# Revisão do Codex para o Claude · Svartifoss

**Atualização de 27/12/2026** — [Terceira rodada sobre letras, cores das capas e paginação da fila](revisao-codex-letras-fila.md).

**26/12/2026 · Base `653abdfa` · Celular e Wear OS**

As duas rodadas já estão aplicadas em `common/`, `mobile/` e `wear/` neste diretório de trabalho. **Não reaplique os patches.** Eles registram apenas as alterações do Codex na data da revisão. Se o código tiver evoluído, use os arquivos atuais como referência.

## Antes de continuar

- Rode `git status --short -uall`. Há arquivos novos que o `git diff` comum omite, inclusive `FontTransfer.kt`, `WatchReports.kt`, `UserFontUpdates.kt` e sete arquivos de teste. Na entrega, as mudanças estavam sem commit.
- A outra sessão também editava o app. Os patches abaixo isolam o trabalho do Codex. Evite incluir ou desfazer alterações de notificações, sessões de mídia e telas que estejam fora deles.
- O pedido atual é analisar o código e executar verificações locais. Deixe o Pixel e o relógio fora desta etapa.
- As duas rodadas preservam os campos protobuf, os caminhos do Data Layer, o identificador dos APKs, a assinatura, a API mínima e os recursos de idioma. As mudanças de sincronização estão detalhadas abaixo.

## 1. Preferências e capas da fila

[Patch da primeira rodada](../tools/codex-review/svartifoss-sync-capas.patch) · 14 arquivos · 13 testes novos.

**Preferências.** O celular consulta uma vez por publicação se todos os relógios conhecidos aceitam o formato compacto. Uma nova tentativa de envio persistente refaz a consulta. O receptor rejeita inventários incompletos, chaves duplicadas e sequências incompatíveis antes de alterar as preferências.

A mensagem rápida pode adicionar ou atualizar chaves. Só o registro persistente de `/Settings` pode remover chaves sincronizadas ausentes. Preserve essa regra mesmo quando a mensagem e o registro têm a mesma sequência. Ao reiniciar após receber só a mensagem, o relógio consulta o registro persistente para recuperar remoções pendentes. As preferências exclusivas do relógio permanecem intactas.

- Código do celular e do módulo compartilhado — [`WatchPreferenceMessage`](../common/src/main/java/com/svartifoss/snfell/common/WatchPreferenceMessage.kt), [`WatchPreferenceSyncCoordinator`](../mobile/src/main/java/com/svartifoss/snfell/WatchPreferenceSyncCoordinator.kt).
- Código do relógio — [`SvartifossWatchApp`](../wear/src/main/java/com/svartifoss/snfell/watch/SvartifossWatchApp.kt), [`PreferencesReceiver`](../wear/src/main/java/com/svartifoss/snfell/watch/communication/PreferencesReceiver.kt), [`WatchPreferenceReceiver`](../wear/src/main/java/com/svartifoss/snfell/watch/communication/WatchPreferenceReceiver.kt), [`PreferenceSnapshotReconciler`](../wear/src/main/java/com/svartifoss/snfell/watch/communication/PreferenceSnapshotReconciler.kt).
- Testes — [`WatchPreferenceMessageTest`](../common/src/test/java/com/svartifoss/snfell/common/WatchPreferenceMessageTest.kt), [`PreferenceSnapshotDeliveryTest`](../mobile/src/test/java/com/svartifoss/snfell/PreferenceSnapshotDeliveryTest.kt), [`PreferenceSnapshotReconcilerTest`](../wear/src/test/java/com/svartifoss/snfell/watch/communication/PreferenceSnapshotReconcilerTest.kt).

**Capas.** O celular confere o domínio real antes de ajustar o tamanho de uma imagem e preserva os parâmetros e o fragmento da URL. O relógio compartilha uma leitura entre linhas visíveis do mesmo álbum. Uma leitura atrasada não pode repovoar uma fila que já foi limpa.

- Código — [`QueueArtworkResolver`](../mobile/src/main/java/com/svartifoss/snfell/music/QueueArtworkResolver.kt), [`QueueCovers`](../wear/src/main/java/com/svartifoss/snfell/watch/communication/QueueCovers.kt).
- Testes — [`SizedArtworkUrlTest`](../mobile/src/test/java/com/svartifoss/snfell/music/SizedArtworkUrlTest.kt), [`QueueCoversTest`](../wear/src/test/java/com/svartifoss/snfell/watch/communication/QueueCoversTest.kt).

## 2. Informações do relógio, controles e fontes

[Patch da segunda rodada](../tools/codex-review/svartifoss-info-fontes.patch) · 20 arquivos · 21 testes novos.

**Informações do relógio.** Atualizações e Novidades consultam apenas o caminho de `WatchInfo`. O celular escolhe o relatório válido mais recente do conjunto consultado e mantém os ícones associados à origem desse relatório. O cache usa o identificador da imagem. Cada botão recebe seu próprio objeto visual para aplicar a cor. Uma leitura substituída perde a possibilidade de atualizar a tela.

No Wear OS, a geração dos PNGs sai da thread principal. O player e o serviço de gestos publicam em sequência. Uma preparação cancelada pode ser descartada. Depois que o envio foi submetido, o próximo aguarda sua conclusão.

- Código — [`WatchReports`](../mobile/src/main/java/com/svartifoss/snfell/config/WatchReports.kt), [`WatchInfoProvider`](../mobile/src/main/java/com/svartifoss/snfell/config/WatchInfoProvider.kt), [`UpdateActivity`](../mobile/src/github/java/com/svartifoss/snfell/update/UpdateActivity.kt), [`WhatsNewActivity`](../mobile/src/main/java/com/svartifoss/snfell/whatsnew/WhatsNewActivity.kt), [`WatchInfoSender`](../wear/src/main/java/com/svartifoss/snfell/watch/communication/WatchInfoSender.kt).
- Testes — [`WatchReportsTest`](../mobile/src/test/java/com/svartifoss/snfell/config/WatchReportsTest.kt), [`WatchInfoDeliveryTest`](../wear/src/test/java/com/svartifoss/snfell/watch/communication/WatchInfoDeliveryTest.kt).

**Fontes importadas.** O celular publica em segundo plano e distingue ausência de arquivo de falha de leitura. A ausência informa uma remoção. Uma falha interrompe a publicação. O relógio escreve em arquivo provisório e confere se a mudança ainda é a mais recente antes de instalar a fonte. Isso impede que uma transferência antiga desfaça uma remoção ou uma troca.

- Código — [`FontTransfer`](../common/src/main/java/com/svartifoss/snfell/common/FontTransfer.kt), [`UserFontStore`](../mobile/src/main/java/com/svartifoss/snfell/view/settings/UserFontStore.kt), [`UserFontListenerService`](../wear/src/main/java/com/svartifoss/snfell/watch/communication/UserFontListenerService.kt), [`UserFont`](../wear/src/main/java/com/svartifoss/snfell/watch/theme/UserFont.kt), [`UserFontUpdates`](../wear/src/main/java/com/svartifoss/snfell/watch/theme/UserFontUpdates.kt).
- Testes — [`FontTransferTest`](../common/src/test/java/com/svartifoss/snfell/common/FontTransferTest.kt), [`UserFontPublicationTest`](../mobile/src/test/java/com/svartifoss/snfell/view/settings/UserFontPublicationTest.kt), [`UserFontUpdatesTest`](../wear/src/test/java/com/svartifoss/snfell/watch/theme/UserFontUpdatesTest.kt).

**Catálogo.** O celular identifica pedidos repetidos pelo par relógio e identificador do pedido, com histórico de 32 entradas. O relógio agrupa verificações pendentes e confere se já tem a família da revisão atual antes de abrir o arquivo. Uma falha de transferência permite nova tentativa.

- Código — [`CatalogFontSender`](../mobile/src/main/java/com/svartifoss/snfell/view/settings/CatalogFontSender.kt), [`CatalogFontReceiver`](../wear/src/main/java/com/svartifoss/snfell/watch/communication/CatalogFontReceiver.kt), [`FetchedFonts`](../wear/src/main/java/com/svartifoss/snfell/watch/theme/FetchedFonts.kt).
- Testes — [`CatalogFontRequestsTest`](../mobile/src/test/java/com/svartifoss/snfell/view/settings/CatalogFontRequestsTest.kt), [`CatalogFontTransfersTest`](../wear/src/test/java/com/svartifoss/snfell/watch/communication/CatalogFontTransfersTest.kt).

## Validação local

A suíte final passou com **9.440 execuções**, sem falhas, erros ou testes ignorados. A contagem inclui repetições entre variantes. Os 34 casos novos das duas rodadas estão nesse total.

| Módulo | Execuções |
| --- | ---: |
| `common` | 2.292 |
| `mobile` | 5.180 |
| `wear` | 1.964 |
| `wearutils` | 4 |

Use JDK 21 e o SDK configurado no `local.properties`. O Kapt incremental falhou ao gerar `ActionListTransmitterFactory` durante uma execução direcionada. A geração completa resolveu o problema na validação. Os parâmetros abaixo valem apenas para o comando.

```bash
./gradlew --max-workers=1 --console=plain -Pkotlin.daemon.jvmargs=-Xmx3072m -Pkapt.incremental.apt=false test --continue
git diff --check
```

### Reproduzir os ensaios na JVM

A partir da raiz, execute os comandos abaixo. O [script](../tools/codex-review/verificar.sh) coloca as classes auxiliares em `build/codex-review/` e também executa a medição de letras da terceira rodada.

```bash
./gradlew :common:compileDebugKotlin :wear:compileGithubDebugKotlin
bash tools/codex-review/verificar.sh
```

O [ensaio de sincronização](../tools/codex-review/SyncExercise.java) conferiu 2.000 ciclos de codificação e decodificação, 10.000 entradas truncadas, 1.000 revisões com entregas fora de ordem e 500 reinicializações simuladas do receptor.

A [medição de cópia](../tools/codex-review/FontCopyAllocation.java) usou arquivos sintéticos, três aquecimentos e nove medições por caso. A tabela mostra a mediana dos bytes alocados pela thread durante a abertura, cópia e fechamento dos fluxos. As saídas foram comparadas byte a byte e eram idênticas. Veja os [resultados originais](../tools/codex-review/alocacoes.txt).

| Tamanho do arquivo | Leitura inteira com `readBytes` | Cópia com `copyFontTo` |
| --- | ---: | ---: |
| 2 MiB | 4.202.888 bytes | 8.528 bytes |
| 4 MiB | 8.397.192 bytes | 8.528 bytes |

Os limites continuam em 2 MiB para importações e 4 MiB para o catálogo. O celular conta os bytes restantes de um arquivo grande para mostrar o tamanho correto no aviso. O relógio interrompe a leitura no primeiro byte excedente.

## O que continua em aberto

- A medição cobre apenas a cópia na JVM. Consumo de bateria, memória total do app, latência do Bluetooth e fluidez da interface continuam sem medição nos dispositivos.
- `WatchInfoSender` ainda usa `defaultDisplay` e `getSize()`. O compilador sinaliza essas chamadas antigas. O cálculo foi preservado para manter as dimensões usadas pelo celular.
- Quando o usuário retomar a validação nos dispositivos, os cenários mais úteis são remover uma fonte em transferência, abrir Controles durante uma mudança de gesto e reiniciar o relógio entre a mensagem rápida e a atualização persistente das preferências.
