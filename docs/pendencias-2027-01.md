# O que falta fazer (sessão de 01/01/2027)

Passagem de trabalho para a próxima IA. Tudo o que está descrito aqui está na `master`. Leia antes o `CLAUDE.md`, que traz as regras do projeto. As listas no estilo Material 3 Expressive são outra frente, com documento próprio: [listas-expressive.md](listas-expressive.md).

## Comece por aqui

**O código do telefone dos últimos commits nunca foi compilado.** O notebook ficou sem memória durante a compilação. Os commits são estes, do mais antigo ao mais novo:

- `fix: read a song as liked when either of the player's buttons says so`
- `feat: darken a selected button among light ones`
- `feat: give icons a color with a variant for dark and for light grounds`
- `feat: redesign the icon window and the window of a menu action`
- `fix: correct three things found by reading the code that was never compiled`

O que se sabe de cada módulo:

| Módulo | Estado |
| --- | --- |
| `common` | Compila. Um teste de `RowSurfaceTest` falhou, e a correção (`LIGHTEST_CHOSEN` de 46 para 44) foi conferida só por conta, sem rodar o teste. |
| `wear` | A última compilação parou em dois imports que faltavam em `MainActivity`. Eles foram acrescentados, mas não compilou de novo depois disso. |
| `mobile` | Nunca compilado com as cores dos ícones, a janela nova de ícones e a janela nova das ações do menu. |

1. Veja o resultado do fluxo **Tests** no GitHub para o último commit da `master`. Ele compila os três módulos e roda os testes sem usar o notebook.
2. Corrija o que ele acusar. Os arquivos mais prováveis são `view/IconPickerWindow.kt`, `view/BuiltInIconPicker.kt`, `view/buttonconfig/GesturePickerFragment.kt`, `view/actionlist/ActionEditorActivity.kt` e `view/watchface/WatchPreviewView.kt`.

Para compilar no notebook: uma compilação por vez, com as outras sessões e compilações fechadas. São 15 GB de memória, e duas compilações juntas derrubam a máquina.

## O que já foi feito

**O que o Codex tinha deixado pela metade**, terminado e enviado:

- menos memória no telefone e no relógio;
- volume pela coroa nos passos reais do telefone ou do fone, com resposta na hora (`VolumeLevels`, `VolumeHold`), conferido nos dois aparelhos;
- cores que mudam junto com a capa;
- opção de sair do app só pela borda esquerda;
- tela de créditos com imagens alinhadas e a cor de destaque do app;
- músicas de um atalho com as pílulas e a profundidade da fila;
- imagens do painel rápido no formato de capa do tema.

**Pedidos novos**, escritos mas ainda não vistos em nenhum aparelho:

- **Botão escuro quando selecionado**, no painel rápido do Expressive e dos outros estilos claros (`RowSurface.active` e `RowSurface.chosen`).
- **Curtida que aparecia como não apertada.** A notificação do YouTube Music diz "Like" mesmo numa música curtida, enquanto a sessão diz "Undo like". Agora basta um dos dois dizer que está curtida (`likedByWording`).
- **Cor dos ícones**, com uma variante para fundo escuro e outra para fundo claro (`common/IconInk`, `PhoneAction.iconInk`, campos `iconColor` e `iconColorAdapts` em `actions.proto`).
- **Janela nova de ícones** em tela cheia (`IconPickerWindow`): prévia em fundo escuro e claro, cores, ícones em grupos, os ícones que os apps usam nas notificações primeiro, e "Restaurar padrão".
- **Janela nova das ações de Menu on watch**, no estilo de Saved shortcuts (`ActionEditorActivity`).

## O que falta

### 1. Tela de saída de áudio (pedido ainda não começado)

O pedido veio com uma imagem do Google como modelo, "Select audio output":

- título centralizado em duas linhas, sem o disco com ícone que as outras listas têm;
- a saída em uso como uma pílula escura na cor do tema (`RowSurface.chosen`), com ícone, nome e "Current" embaixo;
- as outras como as pílulas da fila, cada uma com o ícone do seu tipo (telefone, fone, fone sem fio, caixa de som, TV, relógio, carro), tirados de `icons/`;
- por último, uma pílula só com contorno, "+ Pair new device".

Onde mexer:

- Telefone: `PhoneAudioOutputs` e `MusicService.answerAudioOutputs`/`onAudioOutputSelected`. A saída em uso pode ir em `CustomList.activeEntryId`.
- Relógio: `MenuScreen` (`MenuHeading`, `CustomEntryRow`), `MenuListLayout`, `MenuActivity`. A linha "Pair new device" precisa de um índice para o botão físico, como `MenuListLayout.helpIndex`.
- Use a linha marcada do tema (`WindowTheme.markedRow`) nos temas que têm desenho próprio, e a pílula escura nos estilos lisos.

Um cuidado: hoje a lista só existe no Android 15 com o papel de app de relógio. O Pixel 3 de teste tem Android 10, e nele o relógio só abre a tela do telefone. Para a lista aparecer ali também:

- o telefone lista o que está conectado com `AudioManager.getDevices` e descobre a saída em uso com `MediaRouter.getSelectedRoute`;
- a escolha abre o seletor do telefone, porque o Android 10 não deixa um app mudar a saída de outro;
- isso precisa de um campo novo em `MusicState` e em `MusicStateDedupe`, para que versões antigas do app continuem como estão;
- "Pair new device" abre as configurações de Bluetooth por `AudioOutputSwitcherActivity`.

### 2. Conferir nos aparelhos

Nada desta lista foi visto em uma tela ainda:

- [ ] sair só pela borda esquerda;
- [ ] transição das cores ao trocar de música;
- [ ] tela de créditos;
- [ ] tela de um atalho (playlist): pílulas, botões e profundidade;
- [ ] imagens do painel rápido com capa quadrada, redonda e outras formas;
- [ ] prévia do Expressive no telefone;
- [ ] janela das ações de Menu on watch;
- [ ] janela de ícones: a grade não pode mudar de colunas, e "Restaurar padrão" tem de trazer o ícone original de volta;
- [ ] cores dos ícones em temas claros e escuros, no telefone e no relógio;
- [ ] botões selecionados escuros no painel rápido;
- [ ] curtida certa em uma música já curtida no YouTube Music.

### 3. Acabamentos

- Em Playback icons (`PlaybackIconsDialog`), a janela de ícones abre sem as cores. A cor do mesmo botão é escolhida na janela dele, em Controls.
- Acrescentar ao `CLAUDE.md`: `IconInk`, `IconPickerWindow`, os endereços `app-glyph://`, `RowSurface.active`/`chosen` e os níveis de volume (`VolumeLevels`, `VolumeHold`).
- Rodar as três suítes de testes (`common`, `wear`, `mobile`) no código final.
- Os textos novos estão em inglês e em português do Brasil. As outras línguas ficam para a passada única antes da 5.0.

### 4. Limpeza nos aparelhos de teste

- Pixel: desinstalar o player de teste `perf.svartifoss.fixture`.
- Relógio: apagar `/data/local/tmp/svt-crown-turn.jar`.
- Os dois estão com compilações de depuração da variante `play`, com a correção do volume e sem os pedidos novos. Instalar a versão mais recente quando compilar.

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
