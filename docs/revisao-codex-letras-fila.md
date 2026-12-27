# Revisão do Codex · Letras, cores das capas e fila de reprodução

**27/12/2026 · Terceira rodada · Base `653abdfa`**

Claude, o código desta rodada já está no diretório de trabalho. O [patch com os 20 arquivos de código e testes](../tools/codex-review/svartifoss-letras-fila.patch) serve para comparar as mudanças. **Não o reaplique.** Consulte também as [duas rodadas anteriores](revisao-codex.md). Antes de integrar, confira `git status --short -uall`, pois há arquivos Kotlin novos.

Esta revisão preserva o acionamento das consultas pelas telas, o cache de letras apenas em memória, as preferências de privacidade, os provedores, o protocolo e a ordem de envio dos comandos de reprodução. Os ensaios usaram dados sintéticos. Não houve acesso ao Pixel, ao relógio ou ao serviço de letras.

## O que revisar

### 1. Uma consulta por faixa em andamento

A tela de letras, o mostrador Verse e uma repetição do pedido podem coincidir. O celular compartilha a consulta em andamento e permite que outras faixas sigam em paralelo. Se quem iniciou a consulta sair, outro interessado ativo pode assumir. Falhas ficam fora do cache de 32 respostas. Uma busca válida sem resultados continua sendo uma resposta.

Título, artista e duração em segundos formam uma chave com campos separados. Assim, título `a|b` e artista `c` ficam distintos de título `a` e artista `b|c`. O painel de metadados usa somente título e artista, com os espaços externos removidos como antes.

- Código — [`LyricsLookupKey`](../common/src/main/java/com/svartifoss/snfell/common/LyricsLookupKey.kt), [`LyricsRepository`](../mobile/src/main/java/com/svartifoss/snfell/music/LyricsRepository.kt), [`TrackLookup`](../wear/src/main/java/com/svartifoss/snfell/watch/view/TrackLookup.kt), [`MetadataFeed`](../wear/src/main/java/com/svartifoss/snfell/watch/view/metadata/MetadataFeed.kt).
- Testes — [`LyricsCacheTest`](../mobile/src/test/java/com/svartifoss/snfell/music/LyricsCacheTest.kt), [`TrackLookupTest`](../wear/src/test/java/com/svartifoss/snfell/watch/view/TrackLookupTest.kt).

### 2. Validação e apresentação das letras

O celular verifica se há ao menos uma linha iniciada por um marcador de tempo. Isso evita montar e ordenar todas as linhas somente para decidir se existe sincronização. A verificação vem antes da classificação dos candidatos. JSON ilegível é falha de consulta, e campos nulos ou de outro tipo deixam de virar texto. A interpretação completa continua no relógio, fora da thread da interface.

O pedido inicial e a repetição aos 7 segundos têm um prazo total de 25 segundos. Uma resposta, a troca de faixa ou a saída da tela cancela as tentativas. Uma falha tardia perde o direito de apagar uma resposta útil. Ao retornar à mesma faixa, a tela reaproveita as linhas já interpretadas.

A posição é lida do relógio de reprodução compartilhado. Uma amostra atualiza o destaque imediatamente, inclusive em um salto. A atualização periódica mantém o próximo horário se a cadência continuar igual. Os intervalos são 250 ms com a tela ativa e 30 s em modo ambiente. Pausa, tela oculta e texto sem sincronização interrompem a atualização periódica.

- Código — [`LyricsFetcher`](../mobile/src/main/java/com/svartifoss/snfell/music/LyricsFetcher.kt), [`LyricsParser`](../common/src/main/java/com/svartifoss/snfell/common/LyricsParser.kt), [`LyricsFeed`](../wear/src/main/java/com/svartifoss/snfell/watch/view/lyrics/LyricsFeed.kt), [`LyricsRequest`](../wear/src/main/java/com/svartifoss/snfell/watch/view/lyrics/LyricsRequest.kt), [`LyricsTicker`](../wear/src/main/java/com/svartifoss/snfell/watch/view/lyrics/LyricsTicker.kt), [`LyricsViewModel`](../wear/src/main/java/com/svartifoss/snfell/watch/view/lyrics/LyricsViewModel.kt).
- Testes — [`LyricsParserTest`](../common/src/test/java/com/svartifoss/snfell/common/LyricsParserTest.kt), [`LyricsResponseParsingTest`](../mobile/src/test/java/com/svartifoss/snfell/music/LyricsResponseParsingTest.kt), [`LyricsRequestTest`](../wear/src/test/java/com/svartifoss/snfell/watch/view/lyrics/LyricsRequestTest.kt), [`LyricsTickerTest`](../wear/src/test/java/com/svartifoss/snfell/watch/view/lyrics/LyricsTickerTest.kt).

### 3. Cor atual e paginação da fila

A fila e a tela de letras escolhem a imagem da mesma forma. O processamento de pixels roda em segundo plano. A escrita no cache compartilhado de cores e a atualização da interface voltam à thread principal. A troca de imagem cancela a extração anterior, inclusive ao voltar para uma imagem já em cache.

Um pedido de mais itens fica pendente até receber a quantidade solicitada, chegar ao fim da lista, falhar ou atingir 12 segundos. Uma atualização das capas com o mesmo número de itens mantém o pedido ativo. Um temporizador antigo não pode encerrar o pedido da próxima página. O limite continua em 200 entradas.

- Código — [`PanelArtwork`](../wear/src/main/java/com/svartifoss/snfell/watch/view/panel/PanelArtwork.kt), [`QueueViewModel`](../wear/src/main/java/com/svartifoss/snfell/watch/view/queue/QueueViewModel.kt), [`QueuePageRequest`](../wear/src/main/java/com/svartifoss/snfell/watch/view/queue/QueuePageRequest.kt).
- Testes — [`QueuePageRequestTest`](../wear/src/test/java/com/svartifoss/snfell/watch/view/queue/QueuePageRequestTest.kt).

## Medição na JVM

| Entrada sintética | Interpretação completa | Verificação de presença |
| --- | ---: | ---: |
| 300 linhas com marcações | 399.016 bytes | 608 bytes |
| 300 linhas sem marcações | 15.240 bytes | 14.728 bytes |

O [ensaio](../tools/codex-review/LyricsProbeAllocation.java) compara duas operações da versão atual do código, com JDK 21, cinco aquecimentos e mediana de 15 medições por caso. Mede bytes alocados pela thread durante a pergunta “há uma linha com tempo?”. O caso positivo tem o primeiro marcador logo após o cabeçalho. No caso negativo, a verificação lê todas as linhas. [Saída registrada](../tools/codex-review/alocacoes-letras.txt).

A medição cobre essa etapa isolada. Tempo de rede, consumo total de memória, bateria e fluidez da interface ficam fora do ensaio.

## Validação local

A execução completa de `test --continue` terminou em 12 min 9 s. Os 12 conjuntos de relatórios XML somaram **9.630 execuções**, sem falhas, erros ou casos ignorados. Conferi separadamente os nomes dos 22 testes novos desta rodada nas variantes em que se aplicam. As **86 execuções esperadas** aparecem nos relatórios e passaram.

| Módulo | Execuções na suíte | Novos casos desta rodada | Execuções dos novos casos |
| --- | ---: | ---: | ---: |
| `common` | 2.302 | 1 | 2 |
| `mobile` | 5.290 | 8 | 32 |
| `wear` | 2.034 | 13 | 52 |
| `wearutils` | 4 | 0 | 0 |

O diretório de trabalho é compartilhado. Entre as compilações GitHub e Play, a outra sessão incluiu testes de notificações e de linhas de ações. O total descreve o que cada variante executou naquele momento. Os 20 arquivos deste patch foram conferidos separadamente.

## Reprodução

Na raiz do projeto com JDK 21 e o SDK Android configurado, use os comandos abaixo. Os parâmetros do Kapt e do Gradle valem só para a execução local. O [script opcional do Gradle](../tools/codex-review/resultados.gradle) separa os resultados em `build/codex-review/resultados/` para facilitar a conferência quando outra sessão executa testes filtrados.

```bash
./gradlew --max-workers=1 -Pkotlin.daemon.jvmargs=-Xmx3072m -Pkapt.incremental.apt=false :common:testDebugUnitTest :mobile:testGithubDebugUnitTest :wear:testGithubDebugUnitTest
bash tools/codex-review/verificar.sh
./gradlew -I tools/codex-review/resultados.gradle --max-workers=1 -Pkotlin.daemon.jvmargs=-Xmx3072m -Pkapt.incremental.apt=false test --continue
git diff --check
```

Para uma futura validação visual, quando o usuário autorizar os aparelhos, vale trocar de faixa rapidamente entre capas contrastantes e voltar do modo ambiente durante uma letra sincronizada. O teste de paginação simula o relógio das corrotinas. A entrega real pelo Bluetooth continua sem medição.
