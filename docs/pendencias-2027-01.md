# O que falta fazer

Lista única do que está em aberto para a 5.0, atualizada em 02/01/2027. Junta o que estava espalhado em outros documentos (o [roteiro da 5.0](svartifoss-5-roadmap.md), o plano das listas Expressive, os planos dos layouts novos, do vidro e da pinça dupla). Tudo o que está escrito aqui como pronto está na `master`. Leia antes o `CLAUDE.md`, que traz as regras do projeto.

**Os testes passam.** O fluxo **Tests** do GitHub compila os três módulos e roda os testes de `common`, `wear` e `mobile`. O fluxo **Screenshots** faz imagens das telas que dá para abrir sem aparelho (branch `screenshots`).

Para compilar no notebook: uma compilação por vez, com as outras sessões e compilações fechadas. São 15 GB de memória, e duas compilações juntas derrubam a máquina.

## 1. Esperando uma escolha do Snafell

Nada aqui começa sem a resposta dele.

- **Cabeçalho de Notifications e da busca dos Ajustes**, encontrado na revisão de 01/01. O de Watch themes já ficou alinhado com o de Community themes.
- **Deslocar a imagem do always-on contra marcas na tela.** O sistema já faz isso nos relógios que precisam, e o Google pede que os apps não façam. O app ainda desloca a sua. Recomendação: deixar para o sistema.
- **Seis melhorias do always-on**, com imagens já mostradas a ele: botões de tocar em todos os estilos; título mais claro nos layouts desenhados (50% para 65%); trilho na barra de progresso dos que mostram só o trecho ouvido; Verse com título e artista no lugar do verso, que lá muda uma vez por minuto; sinal de música pausada; data e bateria junto da hora.
- **Mini buttons sobre o texto com a tela acesa**, duas propostas com imagens simuladas, nenhuma na master: nos layouts desenhados (neles os mini buttons vêm desligados) a cena inteira fica menor, como já fica no always-on; no Expressive com os botões na lateral, título, artista e tempo ficam no espaço que sobra ao lado deles, e o Próxima continua embaixo do botão do meio. Ficaram para ele porque uma mudança parecida foi desfeita em setembro ([player-chrome-layout-plan.md](player-chrome-layout-plan.md)).
- **Material dos blocos do Bento** (cinza liso, translúcido, vidro ou fundo desfocado), etapa 3 de [shared-pieces-handoff.md](shared-pieces-handoff.md). Primeiro uma imagem com as opções numeradas.
- **Opções que a prévia não consegue mostrar**, em [preview-honesty](preview-honesty/README.md): esconder, explicar ou deixar como estão. A principal: Show Up Next pill não faz nada enquanto os mini botões aparecem.

## 2. Conferir nos aparelhos

Passou nos testes e, quando dava, foi olhado em imagem, mas ninguém viu em um aparelho.

**Saída de áudio**

- [ ] no Pixel 3 (Android 10): Audio output abre a lista no relógio, com a saída em uso marcada, e escolher outra abre o seletor do celular;
- [ ] com um fone Bluetooth conectado: o nome e o ícone certos;
- [ ] Pair new device abre o Bluetooth no celular;
- [ ] num Android 15 com o acesso ligado: escolher já muda o som, sem tocar no celular;
- [ ] painel rápido com o bloco Audio output: o nome do fone em uso aparece em um segundo, muda ao trocar de fone e reabrir o painel, e o toque abre a lista.

**Celular bloqueado** (Android 12 ou mais novo)

- [ ] Ajustes → Apps → Commands with the phone locked mostra o relógio pareado, liga e desliga;
- [ ] com ele ligado e o celular parado e bloqueado por um bom tempo, uma ação do menu do relógio funciona.

**Always-on** (Watch → Always-on)

- [ ] Wear OS 6 ou mais novo: com a tela escurecida, o primeiro toque em anterior, play, próxima, Up Next e num mini botão faz o que o botão diz, e um toque ao lado só acende o relógio;
- [ ] Wear OS 6 ou mais novo: o toque na hora em que o pulso sobe acerta o botão que estava na tela escurecida;
- [ ] Wear OS 5 e 5.1: no Automatic o toque só acende; com Works the buttons, o mesmo toque também aperta o botão;
- [ ] Wear OS 4 ou mais antigo: Tap on the dimmed screen aparece apagado e diz que precisa do Wear OS 5;
- [ ] qualquer versão: os mini botões aparecem em contorno, não pulam de lugar quando o pulso sobe ou desce e cabem na tela, no Expressive, no Classic, no Chat e num layout desenhado;
- [ ] qualquer versão: um tema com o always-on de outro layout, e um com o de Verse, que pede a letra só para essa tela;
- [ ] qualquer versão: bateria de uma noite com e sem os mini botões.

**Relógio**

- [ ] o ícone de curtir do próprio player, num app que não diz se a música está curtida;
- [ ] curtida certa em uma música já curtida no YouTube Music;
- [ ] pinça dupla, gesto de braço e pausa ao tirar do pulso, agora que os sensores ligam fora da tela principal (`SensorCalls`);
- [ ] sair só pela borda esquerda;
- [ ] tela de progresso: tocar perto da velocidade troca a velocidade, e não pausa; os saltos de 5 e 30 segundos pegam o toque na primeira;
- [ ] tela de volume com a barra em pé: aumentar e diminuir com o dedo, sem arrastar a barra;
- [ ] Expressive e Material sobre uma capa quase branca sem escurecimento: título e tempo em preto;
- [ ] Poster, Studio, Classic, Matejdro, Ribbon, Note e Verse sobre uma capa clara: título, artista, tempo, ícones e progresso legíveis, sem piscar na troca de música, e de volta ao branco na capa escura seguinte;
- [ ] transição das cores ao trocar de música;
- [ ] Instant, ao trocar de música: a foto de cima sai inteira e sem engasgo, a de baixo fica, voltar traz a foto de volta, e várias trocas seguidas não deixam foto parada;
- [ ] tela de um atalho (playlist): pílulas, botões e profundidade;
- [ ] imagens do painel rápido com capa quadrada, redonda e outras formas;
- [ ] botões selecionados escuros no painel rápido;
- [ ] os layouts novos: bateria e fluidez (`FrameTimes`, na versão de depuração);
- [ ] o volume baixando antes do timer, e a pausa ao dormir.

**Listas Material 3 Expressive** (Ajustes → Behavior → Lists on the watch, desligadas de fábrica), em movimento:

- [ ] o fim de uma fila com mais de 20 músicas: a seta, o botão crescendo e as barras enquanto carrega;
- [ ] o relógio na pílula no meio da lista, sobre fundos claros e escuros;
- [ ] o menu, com a confirmação pelo botão da coroa;
- [ ] a barra no painel rápido e nas letras;
- [ ] no celular, a prévia em cima das chaves.

**Celular**

- [ ] tela de créditos;
- [ ] janela das ações de Menu on watch;
- [ ] janela de ícones: a grade não pode mudar de colunas, e Restaurar padrão tem de trazer o ícone original de volta;
- [ ] cores dos ícones em temas claros e escuros, no celular e no relógio;
- [ ] a abertura em um Android 12 ou mais novo, do ícone do sistema até a nota, com uma cor de destaque própria;
- [ ] as cores do papel de parede no tema escuro, com e sem True Black;
- [ ] a verificação da instalação até o fim, com o relógio conectado;
- [ ] um aviso do Firebase, com uma campanha de verdade.

## 3. Antes de publicar a 5.0

- **Traduções.** Uma passada só, nos 44 idiomas, quando tudo estiver pronto. Até lá os textos novos entram só em inglês. A lista do que mudou sai do comando no [roteiro](svartifoss-5-roadmap.md#rules-while-50-is-in-progress).
- **Política de privacidade e formulários da Play**, com o que a 5.0 passou a pedir: item F3 do roteiro.
- **Revisão da Play para o relógio**, em telas de 192 dp e 227 dp: item F2.
- **Galeria da comunidade**: os layouts novos e as contagens públicas esperam a versão sair.
- **Só com um relógio com Wear OS 6**: mirar na API 36 (item E3), que muda o always-on de todas as telas.
- **Baseline Profile**: gravar de novo com o código final ([baseline-profile.md](baseline-profile.md)).

## 4. Ideias para depois

Nenhuma está começada, e todas dependem de o Snafell querer.

- **Listas**: botões redondos que mudam de forma quando pressionados; linhas que deslizam para a esquerda e mostram a ação do toque longo; as telas novas de confirmação, como "Continue no celular"; o botão da borda também em See songs.
- **Vidro** no volume, no painel rápido e na pílula Up Next ([aod-gestures-like-glass.md](aod-gestures-like-glass.md)).
- **Peças que se encaixam**: mais medidores, superfícies, textos e movimentos de um layout em qualquer outro ([shared-layout-pieces.md](shared-layout-pieces.md), etapas 2 a 4).
- **Tocar na prévia para editar** aquela parte ([watch-tab-redesign-plan.md](watch-tab-redesign-plan.md), fase 5).
- **Apps de música** ([streaming-app-interop.md](streaming-app-interop.md)): pedir ao Spotify e ao Amazon Music que aceitem o Svartifoss (6.2), tocar as curtidas do SoundCloud pela biblioteca dele (6.3), buscar com o celular bloqueado (6.6), trocar os logotipos que vão no app por símbolos neutros (6.8).
- **Imagens das outras telas** nos temas da comunidade ([theme-screenshots-plan.md](theme-screenshots-plan.md)).

## 5. Limpeza nos aparelhos de teste

- Pixel: desinstalar o player de teste `perf.svartifoss.fixture`.
- Relógio: apagar `/data/local/tmp/svt-crown-turn.jar`.

## Medidas de memória, antes e depois

Medianas nos aparelhos reais, em MiB (PSS). O consumo de bateria não foi medido.

| | Antes | Depois | Diferença |
| --- | ---: | ---: | ---: |
| Pixel 3, prévia do Expressive | 272,9 | 160,8 | −41% |
| Pixel 3, prévia em tela cheia | 433,8 | 252,8 | −42% |
| Pixel 3, em segundo plano | 357,1 | 170,7 | −52% |
| TicWatch, player | 119,2 | 108,2 | −9% |
| TicWatch, player, só a memória exclusiva do app | 82,2 | 35,6 | −57% |

O uso de processador caiu 38% na prévia, 49% na prévia em tela cheia e 13% no player do relógio.
