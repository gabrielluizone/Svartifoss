# Listas Material 3 Expressive no relógio: o que falta

Situação em 1º de janeiro de 2027. A opção fica em Configurações → Comportamento → Listas no relógio e vem desligada. O guia técnico está no `CLAUDE.md`, no parágrafo "The newest Wear OS look for the lists".

## Pronto no código

- Barra de rolagem em três partes: listas, letras e painel rápido.
- Relógio em uma pílula, que some durante a rolagem e volta quando a lista para.
- Carregar mais na fila, crescendo da borda de baixo da tela.
- Seta para voltar ao topo: fila, menu, temas, músicas de um atalho e ajuda de gestos.
- Ajustes no celular e textos em inglês e português.

## Falta terminar

1. **Compilar e testar, antes de qualquer outra coisa.** O código entrou na `master` sem ter sido compilado nem testado, por decisão do dono. O último commit antes dele é `cb4f4f93`.
   - Rodar `./gradlew :common:testDebugUnitTest :wear:testGithubDebugUnitTest :mobile:testGithubDebugUnitTest` e corrigir o que aparecer. O GitHub também roda os testes a cada envio, na aba Actions, em "Tests".
   - Os arquivos com mais chance de erro são `ExpressiveChrome.kt`, que é novo, e `QueueScreen.kt`, onde a lista virou uma função usada com e sem o botão da borda.
2. **Juntar com a outra sessão.** A pasta principal tinha mudanças sem commit, e `MenuScreen.kt` foi alterado nas duas. Faça o commit delas antes do `git pull`.
3. **Instalar e olhar no relógio.** Nada foi visto na tela. Com a opção ligada, conferir:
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

## Para conferir: relógio da fila no visual atual

Pelo código, o relógio da fila talvez nunca apareça no visual de sempre: ele só aparece com o cabeçalho no centro da tela, mas no topo da lista quem fica no centro é a primeira música. Não foi confirmado no relógio. Se for verdade, basta mostrar o relógio também quando `!listState.canScrollBackward`, em `QueueScreen.kt`.
