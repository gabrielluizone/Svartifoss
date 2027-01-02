# Listas Material 3 Expressive no relógio: o que falta

Situação em 1º de janeiro de 2027. A opção fica em Configurações → Comportamento → Listas no relógio e vem desligada. O guia técnico está no `CLAUDE.md`, no parágrafo "The newest Wear OS look for the lists".

## Pronto no código

- Barra de rolagem em três partes: listas, letras e painel rápido.
- Relógio em uma pílula, que some durante a rolagem e volta quando a lista para.
- Carregar mais na fila, crescendo da borda de baixo da tela.
- Seta para voltar ao topo: fila, menu, temas, músicas de um atalho e ajuda de gestos.
- Ajustes no celular e textos em inglês e português.

## Falta terminar

1. ~~Compilar e testar.~~ Feito no GitHub: o celular, o relógio e a parte comum compilam e os testes passam. O único erro era a folga entre as partes da barra, que encolhia junto com o ponto na ponta da lista.
2. **Juntar com a outra sessão.** A pasta principal tinha mudanças sem commit, e `MenuScreen.kt` foi alterado nas duas. Faça o commit delas antes do `git pull`.
3. **Instalar e olhar no relógio.** Os prints de `ExpressiveListsScreenshotTest` já mostram a fila e os temas em 192 dp, com a fonte normal e a grande. Na fila aberta na primeira música, a pílula do relógio fica por cima do título. Falta ver em movimento, com a opção ligada:
   - o fim de uma fila com mais de 20 músicas: a seta, o botão crescendo e as barras enquanto carrega;
   - o relógio parado no meio da lista, sobre fundos claros e escuros;
   - o menu, com a confirmação pelo botão da coroa;
   - a barra no painel rápido e nas letras;
   - uma tela pequena (192 dp) e a fonte grande.
4. **Prévia no celular.** Ela ainda não mostra esse visual.
5. **Traduções.** Os outros idiomas entram na passada final da 5.0.

## Ideias que ficaram para depois

- Botões redondos que mudam de forma quando pressionados (Play e Aleatório do atalho, volume e progresso).
- Linhas que deslizam para a esquerda e mostram a ação do toque longo: remover uma busca, pôr na fila, favoritar um tema.
- As telas novas de confirmação, como "Continue no celular".
- O botão da borda também em "Ver músicas", na página do atalho.
