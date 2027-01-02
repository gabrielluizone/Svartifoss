# Material e Expressive ao lado do guia do Google

Comparação de 02/01/2027 com o guia de design do Google para Wear OS (layout adaptável, controles de mídia, cor e tipografia) e com a orientação de qualidade para apps de relógio. Medida no app de verdade em telas de 192, 225 e 240 dp, com capa escura, capa clara e sem capa. O TicWatch Pro 5 tem 233 dp, então vale para ele a coluna de tela grande.

"Dp" é a medida do Android: 48 dp são uns 7 mm no relógio, o tamanho mínimo que o Google pede para um alvo de toque.

## O que foi corrigido

| O guia pede | Como estava | Como ficou |
| --- | --- | --- |
| Alvo de toque de 48 dp | Velocidade, na tela de progresso: 40 x 20, e errar por pouco pausava a música | 48 x 48, ou o que cabe ao lado dos vizinhos em 192 dp |
| O mesmo | Saltos de 5 e 30 segundos: 42 em qualquer relógio | 48 a partir de 225 dp, 42 a 44 em 192 dp |
| O mesmo | Volume com a barra em pé: 40 | 48, sem cobrir a barra |
| Contraste de 4,5 para 1 em texto pequeno | Artista no Material: 3,5 com capa escura e 3,9 sem capa | Perde transparência até chegar a 4,5 |
| O mesmo | No Expressive, no Material, no Glance e no KitKat, a cor do artista era medida na parte de baixo da capa, e o texto fica em cima | Medida onde o texto está |
| O mesmo | Título, tempo e botões brancos sobre capa quase branca sem escurecimento | Pretos só nesse caso |
| O mesmo | Em todos os layouts que escrevem sobre a capa: título, artista, tempo, ícones, progresso e mini buttons somem numa capa clara, e as linhas fracas também num tom médio | Uma regra só (`CoverInk`): cada linha medida onde está. O que se lê não muda, o que está fraco fica mais forte, o que some fica escuro, e onde a capa é clara de um lado e escura do outro a letra ganha uma sombra suave. Tamanhos e desenhos iguais |
| O mesmo | Hora do alto da tela em White sobre uma capa dessas, em todos os layouts com essa hora | Preta só nesse caso, ou com a sombra suave onde a capa mistura claro e escuro |

Uma cor escolhida pelo usuário fica como foi escolhida: a do relógio, como Gold ou Custom, a do progresso e a da letra da música. No progresso, o que escurece é só a parte que ainda falta, e a letra da música ganha a sombra suave. Título e artista têm a própria chave, "Adapt … for contrast", e é ela que decide. As cenas desenham a própria hora sobre o próprio fundo e não mudam.

## O que já estava certo

| O guia pede | No app |
| --- | --- |
| Anterior e próximo de 42 x 47 (pequeno) e 49 x 60 (grande) | 42 x 50 e 48 x 58 no Expressive |
| Anel de 64 e 80 em volta do play | 62 e 78 no Expressive |
| Controles maiores a partir de 225 dp | Expressive, desde sempre no mesmo ponto |
| Cores tiradas da capa em todas as telas | Player, fila, menu, painel rápido, volume e saída de áudio |
| Coroa muda o volume, com o indicador na lateral | Igual |
| Botões de baixo com 48 dp ou mais | Mini botões, em qualquer tamanho |
| Fonte que não corta com a letra do sistema aumentada | Conferido em 1,24 |
| Fila, menu e listas usando a largura toda | Conferido em 227 dp |

## O que o Snafell decidiu (02/01/2027)

Propostas que mudavam um visual aprovado. Não propor de novo as recusadas.

- **Play maior no Expressive: recusado.** O guia pede 54 e 70, e o app fica com 48 e 62.
- **Controles maiores no Material em tela grande: recusado.** O guia pede um anel de 80, e o app fica com 70.
- **Regra dele para tudo:** o tamanho dos botões não muda. Uma correção de toque aumenta só a área que o dedo acerta, nunca o desenho.
- **Letras maiores no Expressive: não escolhido.** O guia pede 18 e 15, e o app fica com 16 e 11.
- **Saída de áudio na tela de volume: recusado ali**, porque estraga o desenho da tela. Ela entrou no painel rápido, como um bloco opcional que não vem em nenhum painel de fábrica.

## O que não seguir, e por quê

- **No máximo dois botões embaixo no relógio pequeno.** Quem usa escolhe quantos quer, e os três cabem com 48 dp.
- **Botão de mais opções sempre à vista.** Os gestos são a ideia do app, e ele os ensina.
- **Roboto Flex em tudo.** A fonte é escolha de cada tema, e Roboto Flex está na lista.
- **Tudo cinza quando não há capa.** O app usa a cor do tema.
- **Os mesmos tamanhos nos layouts com identidade própria.** O guia vale para Expressive e Material, e não para os outros.

## Para quando houver um relógio mais novo

- **Cores do mostrador quando não há capa**: Wear OS 6 ou mais novo.
- **Pinça dupla do próprio sistema** (Wear OS 7, Compose 1.7, ainda em teste): o app já tem a dele.
- **Trocar a saída de áudio pelo seletor do sistema**: Wear OS 7.
