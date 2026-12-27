# Revisão do Claude · Trabalho do Codex no Svartifoss

**27/12/2026 · Base `653abdfa` · Celular, Wear OS e `common`**

Revi as três rodadas que o Codex entregou: [preferências, capas, informações do relógio e fontes](revisao-codex.md) e [letras, cores das capas e fila](revisao-codex-letras-fila.md). **O trabalho é bom e fica.** Nenhuma alteração foi desfeita. Três pontos das duas primeiras rodadas precisaram de correção. Os outros problemas que corrigi vieram do encontro entre as sessões ou já estavam no código.

**A terceira rodada, de letras e fila, passou sem correção.** Li o patch inteiro de novo contra o código atual e não achei regressão nem conflito com as minhas mudanças ou com o ramo `glass-controls`. Dela saiu uma melhoria: a tela de letras e o layout Verse trabalham menos enquanto a música toca (seção 3).

**Da quarta rodada, de fontes, uma parte saiu.** Por decisão sua, o tempo da faixa voltou à regra anterior. O resto foi mantido (seção 2).

Tudo está em `master`, com um commit por assunto. O push não foi feito. Nada foi visto no Pixel ou no relógio, como pedido.

## 1. Alterações aprovadas

Li todas as mudanças das três rodadas e comparei cada uma com o commit base. Os trechos abaixo são os que mais pesam.

**Preferências**

- **O envio não para mais.** Uma tarefa cancelada pelo Play Services encerrava a fila de envio, e o relógio só voltava a receber mudanças quando o app do celular reiniciava. O defeito está na 4.4.4 publicada. A troca do `CancellationException` por `ensureActive()` resolve, e é a correção mais importante das três rodadas.
- O relógio recusa o pacote inteiro quando o inventário está incompleto, uma chave se repete ou as sequências não batem. Está certo, porque uma chave ausente autoriza apagar.
- Ao abrir, o relógio lê o registro guardado e recupera remoções que a mensagem rápida não pode fazer.
- O celular pergunta uma vez por publicação se os relógios aceitam o formato compacto, e pergunta de novo a cada nova tentativa.

**Capas e fila**

- `sizedArtworkUrl` confere o domínio real e preserva parâmetros e fragmento do endereço.
- `QueueCovers` lê uma vez a capa que várias linhas dividem. Uma leitura atrasada não repovoa uma fila que já foi solta.
- `PanelArtwork` cancela a extração de cores da capa anterior. Antes, ela podia chegar depois e pintar a tela com a cor errada.
- `QueuePageRequest` impede que o temporizador de um pedido antigo encerre o seguinte. O pedido também não fica preso: o celular manda a quantidade pedida ou avisa que a fila acabou, e sem resposta ele termina em 12 segundos.

**Informações do relógio e fontes**

- `WatchReports` escolhe o relatório mais recente e guarda os ícones pelo identificador da imagem. `WatchInfoSender` gera os PNGs fora da thread principal e publica em sequência.
- `copyFontTo` copia em blocos. Repeti a medição do Codex e o resultado foi o mesmo: 8.528 bytes alocados para uma fonte de 2 MiB, contra 4.202.888.
- `UserFontUpdates`, `CatalogFontTransfers` e `CatalogFontRequests` ordenam trocas e remoções e evitam transferências repetidas.

**Letras**

- **A palavra “null” no lugar da letra** era um defeito real da versão publicada. O `optString` do Android transforma um campo nulo no texto `null`, e uma faixa instrumental chegava ao relógio assim.
- Resposta ilegível agora é falha, e não “sem letra” guardada no cache.
- `LyricsCache` divide a consulta em andamento e passa a vez quando quem pediu sai. `LyricsRequest` junta os dois envios num prazo único de 25 segundos. Uma falha tardia não apaga uma resposta boa, e uma resposta boa que chega depois do prazo ainda aparece.
- `LyricsTicker` só lê a posição com a letra sincronizada, a música tocando e a tela à vista.
- Comparei o interpretador novo com o antigo em 400 mil textos aleatórios, 119.592 deles com linhas sincronizadas. O resultado foi igual em todos.

**Suspeitas que descartei**, para ninguém precisar refazer: o bloqueio de `FetchedFonts.store`; a importação e a remoção de fonte no celular, que já rodam fora da thread principal; os bloqueios aninhados em `CatalogFontTransfers`; o nome fixo do arquivo provisório no celular; uma falha antiga cancelando um pedido novo de letra; e o nome da música nos avisos de busca de letra, que podem acompanhar um relatório de falha, como a política de privacidade já explica.

## 2. Correções

### Nas rodadas do Codex

**As informações do relógio podiam congelar** (rodada 2). [`WatchInfoProvider`](../mobile/src/main/java/com/svartifoss/snfell/config/WatchInfoProvider.kt) passou a definir `value` dentro do tratamento de erros do Play Services, que engole qualquer exceção. Se uma tela lançasse uma exceção ao receber o valor, o LiveData ficaria preso e não entregaria mais nada até o app reiniciar. Conferi isso no bytecode da versão 2.9.4 da biblioteca. O valor voltou a passar por `postValue`. Nenhuma tela lança exceção ali hoje, então era um risco, sem caso observado.

No mesmo arquivo, um segundo relógio podia entregar com atraso um relatório antigo e ficar com a tela. Isso já existia. Agora decide o conjunto de relatórios guardados, e não o lote que chegou.

**Pedaços de fonte ficavam no relógio** (rodada 2). Cada importação usa um arquivo provisório com nome novo, de até 2 MiB. Se o processo morresse no meio da transferência, ninguém o apagava. Os provisórios agora saem na abertura do app ([`FontTransfer`](../common/src/main/java/com/svartifoss/snfell/common/FontTransfer.kt)).

**Uma nova tentativa podia passar na frente de uma mudança mais nova** (rodada 1). `resetFormatForRetry()` esperava uma consulta em andamento entre pegar a última publicação e entregá-la. Uma publicação feita nesse intervalo seria trocada pela antiga, e as remoções dela não chegariam ao registro persistente. Não achei um caminho atual que chegue lá. A função deixou de suspender, e as duas etapas acontecem de uma vez ([`WatchPreferenceSyncCoordinator`](../mobile/src/main/java/com/svartifoss/snfell/WatchPreferenceSyncCoordinator.kt)).

### Na quarta rodada, de fontes

O Codex começou essa rodada enquanto eu revisava as outras. As últimas mudanças são das 10h25 de 27/12, sem documento nem patch até agora.

**O tempo da faixa voltou à regra anterior**, por decisão sua. Em “Seguir o design”, ele mantém a fonte com que cada layout foi desenhado. A rodada tinha passado o tempo para a fonte do tema em onze layouts: Classic, Matejdro, Expressive, Material, Vinyl, Halo, Aurora, Eclipse, Spectrum, Glance e KitKat. Com uma fonte larga, como Press Start 2P, cinco deles [perdiam o tempo total](../tools/claude-review/largura_do_tempo.py) num relógio de 192 dp. Os layouts novos, que os dois apps desenham com o mesmo código, continuam com o tempo na fonte do tema, porque foram desenhados assim.

**O que ficou da rodada:**

- Frame e Ribbon usam na tela sempre ligada a fonte escolhida, como a miniatura do celular já mostrava.
- A linha de posição do Metadata obedece à fonte escolhida para o tempo.
- Os textos dos layouts novos trocam de fonte assim que ela chega ao relógio.
- Nos layouts novos com Google Sans Flex, o tempo não pega mais o peso do título.

**O sinal de menos do Satellite voltou.** A rodada tinha trocado o “−” do desenho aprovado por um hífen em todas as fontes. Você deixou a escolha comigo, e fiquei com o desenho. O hífen agora só aparece nas quatro fontes que não têm o sinal: Acme, Press Start 2P, Russo One e Silkscreen. Nelas, o “−” faria a linha inteira sair em Google Sans.

**O que corrigi no caminho**, tudo já presente na 4.4.4:

- Glance e KitKat não diziam qual fonte usar. O relógio escrevia o tempo na fonte do sistema, e a miniatura mostrava Google Sans. Agora os dois usam Google Sans.
- A miniatura dava ao tempo o peso, o itálico e a sombra do artista ou do título. No código atual isso acontecia em oito layouts. O relógio usa só a família da fonte, e a miniatura agora faz o mesmo.
- No Metadata, a posição também obedece ao peso e ao itálico escolhidos para o tempo.

### Do encontro entre as sessões

**“Forçar parada” era desfeito.** O serviço, ao encerrar, solta os ícones e as capas do player. Cada um deles reavalia o acesso às notificações, e isso pedia o serviço de volta logo antes de o processo morrer. O Android então abria o app de novo. [`NotificationService`](../mobile/src/main/java/com/svartifoss/snfell/NotificationService.kt) agora tem uma única regra, `isNeeded`, que responde não quando o app está encerrando. O defeito nunca foi publicado.

**A capa que vem da notificação não estava documentada.** Alguns players só põem a capa na notificação, e uma mudança de 26/12, sem commit nem documento, passou a lê-la ali. A política de privacidade dizia que o app só lia os botões, e só com uma opção ligada. Atualizei a [política](privacy-policy.md), a página dela no site, os dois textos do Play Console, o `CLAUDE.md` e o `CHANGELOG.md`. O recurso em si passou na revisão: ele só aceita imagens que já vêm na notificação e confere o título e o artista antes de mostrar.

### Que já estavam no código

| Problema | Correção | Estava na 4.4.4? |
| --- | --- | --- |
| Um servidor sem a versão grande da capa deixava a linha vazia. Muitos vídeos do YouTube não têm `maxresdefault`. | [`QueueArtworkResolver`](../mobile/src/main/java/com/svartifoss/snfell/music/QueueArtworkResolver.kt) tenta o endereço publicado pelo player. | Sim |
| Depois de “letras desativadas nas configurações”, ligar a opção não mudava a tela até a próxima faixa. | [`LyricsFeed`](../wear/src/main/java/com/svartifoss/snfell/watch/view/lyrics/LyricsFeed.kt) pergunta de novo na próxima visita. | Sim, no layout Verse |
| Reabrir a tela de letras ou o layout Metadata pedia tudo outra vez ao celular, com a resposta já guardada no relógio. | Os dois usam a resposta guardada da mesma faixa. | Não |
| Sem o celular por perto, um pedido de fonte que nem saiu contava como feito por um minuto. | [`CatalogFontReceiver`](../wear/src/main/java/com/svartifoss/snfell/watch/communication/CatalogFontReceiver.kt) só conta o que foi enviado. | Não |
| Num dos layouts novos, os menus abertos antes de a fonte do tema chegar ficavam em Google Sans até o app reiniciar. | [`sceneFontFamily`](../wear/src/main/java/com/svartifoss/snfell/watch/theme/SceneFontFamilies.kt) carrega a fonte de novo quando ela chega. | Não |
| No painel rápido, a curtida que o player não oferece aparecia como as outras linhas, e não apagada. | A curva da lista controla a transparência da linha, então quem apaga agora é o título. | Não |

## 3. Novas otimizações

| Onde | Antes | Agora |
| --- | --- | --- |
| Preferências para o relógio, no celular | As 3.850 preferências de uma instalação nova eram lidas na thread principal, na abertura do app e até uma vez a cada 120 ms enquanto um controle deslizava. | [`PreferenceSnapshotReads`](../mobile/src/main/java/com/svartifoss/snfell/PreferenceSnapshotReads.kt) lê em segundo plano, uma leitura por vez, para uma cópia antiga nunca sair depois de uma nova. |
| Memória dessa cópia | 1.525.624 bytes alocados | 922.448 bytes, 40% menos |
| Abertura do app | Duas cópias de tudo para procurar valores antigos | Uma cópia e um quarto da memória |
| Miniatura do relógio | Cerca de 50 exceções lançadas e tratadas por atualização, em cada layout, para ler números guardados como texto | `storedInt` lê o texto direto |
| Ícones na notificação do player | Carregados, conferidos e codificados em PNG a cada atualização, na thread principal. Alguns players atualizam a cada segundo. | Um ícone que é recurso do app é desenhado uma vez |
| Capa maior da faixa atual | Um endereço que falha era pedido de novo a cada estado, até uma vez por segundo | [`RetryPause`](../mobile/src/main/java/com/svartifoss/snfell/music/RetryPause.kt) dobra a espera, de 1 s a 60 s: 9 pedidos em quatro minutos, em vez de até 240 |
| Painel rápido, no relógio | Todas as linhas de ações eram montadas a cada abertura | [`ActionRowsLook`](../wear/src/main/java/com/svartifoss/snfell/watch/view/panel/ActionRowsLook.kt) guarda as linhas enquanto a lista, as cores e a fonte são as mesmas |
| Bluetooth | A letra da mesma faixa atravessava de novo a cada abertura da tela | Atravessa uma vez |
| Barra do verso, na tela de letras e no Verse | De 30 a 56 redesenhos por segundo enquanto a música tocava, mesmo com economia de bateria | [`rememberLineProgress`](../wear/src/main/java/com/svartifoss/snfell/watch/view/DrawnProgress.kt) redesenha só quando ela anda um pixel: de 14 a 36 por segundo. Com economia de bateria, de 2 a 4. |
| Tela de letras | Era recomposta inteira a cada leitura da posição, quatro vezes por segundo | [`LyricsScreen`](../wear/src/main/java/com/svartifoss/snfell/watch/view/lyrics/LyricsScreen.kt) recompõe só a barra, e as palavras quando a letra tem tempo para cada uma |
| Letra na tela sempre ligada | A lista deslizava a cada troca de verso, numa tela que quase não se atualiza | Vai direto para o verso |

A tela de letras mantém o relógio aceso enquanto está aberta, por isso vale a pena cuidar do que ela faz a cada instante. A barra já estava assim antes do Codex, e o teste que vigia esse tipo de repetição não a via.

No painel rápido, um perfil de 25/12 no TicWatch mostrou 173 dos 212 ms de uma abertura nessas linhas. Era uma versão de depuração, e a abertura não foi medida depois da mudança.

## 4. Testes e medições

A suíte completa passou no código que está em `master`: **9.744 execuções, nenhuma falha**, em 5 min 26 s. Só o `wearutils` não rodou de novo, porque nada mudou nele e o Gradle reaproveitou o resultado anterior.

| Módulo | Variantes | Execuções | Falhas |
| --- | --- | ---: | ---: |
| `common` | debug e release | 2.304 | 0 |
| `mobile` | GitHub e Play, debug e release | 5.304 | 0 |
| `wear` | GitHub e Play, debug e release | 2.132 | 0 |
| `wearutils` | debug e release | 4 | 0 |

Numa execução anterior, um teste de fontes falhou em duas variantes e uma terceira não compilou. O Codex estava editando esses arquivos naquele momento, e os três casos passaram na versão atual.

Os relatórios desta execução estão em `build/claude-review/resultados`. A pasta padrão, `build/test-results` de cada módulo, guarda uma execução anterior, com outros números.

Não gerei APK nem uma versão com R8. Os 59 testes em Node do publicador de temas passaram. Os das regras do Firestore não rodaram, porque nada mudou nelas.

Acrescentei 52 testes de regressão, que rodam 198 vezes entre as variantes. Os três que leem o código da tela de letras e do Verse falham com a versão anterior desses arquivos. Com a regra do tempo, saiu um teste do Codex e reescrevi outros dois, porque eles descreviam o comportamento desfeito. O `verificar.sh` do Codex passou inteiro.

**Medições na JVM**, com as preferências de uma instalação nova ([programa](../tools/claude-review/medir.sh), [saída](../tools/claude-review/medicoes.txt)):

| | Antes | Agora |
| --- | ---: | ---: |
| Uma cópia das preferências, memória | 1.525.624 bytes | 922.448 bytes |
| Uma cópia das preferências, CPU | 1,5 ms | 1,6 ms |
| Busca de valores antigos na abertura, memória | 1.581.968 bytes | 406.080 bytes |
| Busca de valores antigos na abertura, CPU | 27,9 ms | 16,5 ms |

A CPU de uma cópia ficou igual. O ganho ali é de memória e de lugar, porque esse tempo saiu da thread que desenha a tela. São números de um computador, úteis para comparar antes e depois. Num celular o tempo é outro.

**Barra do verso**, em redesenhos por segundo, com a função do app simulada a 60 quadros por segundo ([programa](../tools/claude-review/LyricLineFrames.kt), [saída](../tools/claude-review/medicoes.txt)):

| Duração do verso | Tela de letras, antes | Tela de letras, agora | Verse, antes | Verse, agora |
| --- | ---: | ---: | ---: | ---: |
| 2 s | 50,5 | 35,5 | 29,5 | 23,1 |
| 4 s | 54,0 | 26,4 | 29,5 | 20,6 |
| 10 s | 56,5 | 15,7 | 29,5 | 14,3 |

Com economia de bateria são 4 por segundo na tela de letras e 2 no Verse. O número de quadros pedidos não mudou, porque a animação continua rodando entre duas leituras da posição. A simulação conta quadros. O efeito na bateria só o relógio mostra.

Os ícones da notificação e as linhas do painel dependem do Android e só têm teste de lógica, sem medição.

## 5. O que ainda precisa de investigação

- **Bateria, fluidez e tempo de abertura** continuam sem medição nos aparelhos. Só uma versão release responde isso.
- **Fontes já entregues ficam guardadas no Play Services** do celular e do relógio. Apagar economiza espaço, mas precisa de um teste com dois relógios.
- **Fonte importada com a transferência interrompida** não é entregue de novo, porque o registro não muda. O recurso está arquivado, então a prioridade é baixa.
- **A lista de temas é lida na thread principal** ao abrir o app do celular. Só pesa para quem tem muitos temas. Mover exige cuidado com um tema salvo ao mesmo tempo.
- **O `CHANGELOG.md` tem dois blocos `Unreleased`**, já no último commit. Convém juntá-los antes do próximo lançamento, para nenhuma nota ficar de fora.

### Letras: melhorias que deixei anotadas

- **O verso acende um pouco depois da hora.** A posição é lida a cada 250 ms na tela de letras e a cada 500 ms no Verse, um atraso médio de 125 ms e de 250 ms. Dá para marcar uma leitura para o começo exato do próximo verso. Quem decide se ficou bom é o ouvido, com o relógio no pulso.
- **Pular músicas com a letra na tela** faz uma busca para cada uma. Esperar meio segundo antes de pedir evitaria as que ninguém vai ler.
- **Uma busca que passa de 7 segundos** é pedida de novo pelo relógio. O celular consulta o serviço uma vez só, mas a letra atravessa o Bluetooth duas vezes.
- **Quando a consulta exata falha, o celular desiste** sem tentar a busca comum, que poderia responder.
- **A barra do verso ainda pede quadros quase sem parar**, embora desenhe menos. Os layouts novos pedem um quadro por pixel andado, e a barra poderia fazer o mesmo. Antes, vale medir no relógio quanto isso pesa.

## 6. Próximas etapas

**Você já decidiu, em 27/12**

- O tempo da faixa mantém a fonte de cada layout. Está feito (seção 2).
- A imagem de fundo continua como está. Com capa online, foto do artista ou imagem própria, o celular manda cerca de 60 KB a mais por faixa, mesmo com o relógio fechado. Em troca, a imagem certa já está lá quando a tela abre.
- Os commits e a junção com `master` estão feitos. Cada commit compila sozinho, testes incluídos; a suíte completa rodou no último. `git log --oneline 653abdfa..master` mostra a lista.

**Falta a sua autorização para o push.** O repositório é público. Com o push, a política de privacidade nova também entra no ar no site.

**No próximo envio ao Google Play**

- Atualizar no Console a declaração do acesso às notificações com o [texto novo](play-console-notification-access-declaration.md), que agora inclui a capa.

**Quando os aparelhos estiverem liberados**

- Forçar parada pela notificação. O app precisa continuar fechado.
- Mudar um tema com o app do relógio fechado e reiniciar o relógio logo depois.
- Abrir as letras duas vezes na mesma música. Desligar as letras, abrir, ligar e abrir de novo.
- Acompanhar uma letra sincronizada e ver se a barra do verso continua suave. Repetir com economia de bateria, quando ela deve andar em passos. Baixar o pulso e ver se o verso certo aparece na tela sempre ligada.
- Abrir o painel rápido duas vezes. Depois mudar a cor, a fonte e a curtida, e conferir as linhas.
- Ver na fila a capa de um vídeo do YouTube sem versão grande.
- Escolher uma fonte que o relógio não tem, com o celular longe, e aproximar os dois.
- Trocar a fonte do tema com o tempo em “Seguir o design”. O tempo do Expressive e do Material não deve mudar. No Glance e no KitKat, ele deve aparecer em Google Sans, igual à miniatura do celular.

**Com uma versão release**

- Medir a abertura dos dois apps e do painel rápido.
- Comparar a bateria do relógio numa tarde de música antes e depois.

**Ao juntar com `glass-controls`**

- Simulei a junção com o ramo em `4b7e2b4f`, já com a mudança do tempo. Houve um só conflito, nas linhas de `import` do `MainActivity.kt` do relógio. O ramo não mexe em nenhum arquivo de letras ou de fila.
- Se o vidro entrar nas linhas do painel rápido, o estilo dele precisa entrar em `ActionRowsLook`. Rode `ActionRowsContractTest` depois de juntar.

## 7. Para o Codex revisar

- [Patch com as minhas mudanças](../tools/claude-review/svartifoss-revisao-claude.patch), só para leitura. A base é `653abdfa` com as três rodadas e as mudanças da outra sessão. **Não reaplique.** Quatro arquivos dele já mudaram de novo na quarta rodada: `WatchPreviewView.kt`, `FetchedFonts.kt`, `UserFont.kt` e o `MainActivity.kt` do relógio. O `CLAUDE.md` mudou de novo com a decisão sobre o tempo. Os patches são anteriores aos commits: o sinal de menos e os textos sobre a capa da notificação só estão em `master`.
- **Fonte do tempo.** “Seguir o design” significa a fonte de cada layout, por decisão do usuário. Não volte a ligar o tempo à fonte do tema. As exceções são os layouts novos. O que mudou está em [outro patch](../tools/claude-review/svartifoss-tempo-da-faixa.patch), também só para leitura. [`FaceElementsContractTest`](../wear/src/test/java/com/svartifoss/snfell/watch/view/face/FaceElementsContractTest.kt) recusa um tempo sem fonte definida, e [`WatchPreviewParityTest`](../mobile/src/test/java/com/svartifoss/snfell/res/WatchPreviewParityTest.kt), um tempo com o peso de outra linha.
- **Leitura das preferências.** Uma edição durante a leitura pede outra leitura. `stop()` e a atualização manual passam pelo mesmo caminho. Os testes são [`PreferenceSnapshotReadsTest`](../mobile/src/test/java/com/svartifoss/snfell/PreferenceSnapshotReadsTest.kt) e [`PreferenceSnapshotDeliveryTest`](../mobile/src/test/java/com/svartifoss/snfell/PreferenceSnapshotDeliveryTest.kt).
- **Linhas do painel.** Tudo o que muda o desenho de uma linha precisa estar em `ActionRowsLook`. [`ActionRowsContractTest`](../wear/src/test/java/com/svartifoss/snfell/watch/view/panel/ActionRowsContractTest.kt) segue o código e acusa um campo esquecido.
- **Barra do verso.** Uma animação que persegue a posição da música nunca descansa, mesmo sem parecer uma repetição. [`MotionLoopContractTest`](../wear/src/test/java/com/svartifoss/snfell/watch/util/MotionLoopContractTest.kt) agora cobre esse caso, e [`LyricsScreenContractTest`](../wear/src/test/java/com/svartifoss/snfell/watch/view/lyrics/LyricsScreenContractTest.kt) impede que a tela volte a ser recomposta inteira.
- **Ícones da notificação.** A chave junta o app, a data da última atualização dele e o número do recurso (`publishedIconKey`). Um ícone enviado como imagem não tem identidade e é desenhado sempre.
- **Capa da notificação.** Ela não aparece em nenhum dos seus documentos e já existia no diretório quando comecei. O commit dela é `feat(notifications): use the cover from the media notification`.
- **Acesso às notificações.** Um novo motivo para manter o serviço entra em `isNeeded`, o único lugar que responde isso. [`ListenerBindingContractTest`](../mobile/src/test/java/com/svartifoss/snfell/notifications/ListenerBindingContractTest.kt) confere.

Para repetir as medições, compile e rode:

```bash
./gradlew :mobile:compileGithubDebugKotlin :wear:compileGithubDebugKotlin :common:compileDebugUnitTestKotlin
bash tools/claude-review/medir.sh [cópia do projeto compilada em 653abdfa]
bash tools/claude-review/quadros.sh
bash tools/codex-review/verificar.sh
```
