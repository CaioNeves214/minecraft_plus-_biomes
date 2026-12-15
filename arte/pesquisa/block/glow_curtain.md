# Pesquisa: block/glow_curtain

**Pedido:** refazer a cortina luminosa com a luz em degradê, com formato de vinha de verdade, mais ar entre os fios, e
brilhando no jogo.

**Parente real:** não há vinha que brilhe. O parente mais próximo são as larvas *Arachnocampa*, que penduram fios de seda
com gotas que brilham nas cavernas da Nova Zelândia; a forma de vinha pendente vem das trepadeiras.

## Fontes

Pesquisa feita antes da regra 11 pedir de 5 a 6 fontes: são 3.

1. [Arachnocampa (Wikipedia)](https://en.wikipedia.org/wiki/Arachnocampa): a larva tece um ninho no teto e solta
   dezenas de fios de 30 a 40 cm, com gotas de muco espaçadas como contas num cordão.
2. [The Glowing Spider-Worms of New Zealand (Scientific American)](https://www.scientificamerican.com/blog/artful-amoeba/the-glowing-spider-worms-of-new-zealand/):
   de perto, os fios parecem um lustre brilhante.
3. [Glowworms turn cave ceilings into underground starfields (EarthSky)](https://earthsky.org/earth/glowworms-turn-cave-ceilings-into-underground-starfields/):
   no escuro, o teto parece um céu estrelado.

## O que vira textura

| Aspecto | O que o real mostra | Como fica em 16 px |
| :--- | :--- | :--- |
| Forma e estrutura | Fios verticais finos, separados, pendentes | Três caules de 1 px que entortam a cada 2 a 4 px, com 60% de ar |
| Material e superfície | Seda fina; gotas úmidas | Caule escuro de cor própria; folhinhas pendentes |
| Luz | A luz está nas gotas, espaçadas ao longo do fio | Gota de 2×2 com centro quase branco; a luz se espalha pelas folhas e pelo caule vizinhos |
| Cor e variação | Azul-esverdeado | Rampa `ciano`; folhas com brilho fraco próprio |
| Movimento e partículas | Fios parados no ar úmido | Sem animação |

## Como entra no mod

- **Visão do mod:** trepadeiras brilhantes pendentes da copa, vistas nos conceitos; mistério.
- **Minecraft:** âncoras `cave_vines_plant`, `weeping_vines_plant`, `cave_vines_lit`; regras 12 (luz em degradê),
  15 (nada reto por muito tempo) e 19 (brilho desenhado em cor).
- **Ficou de fora:** o tamanho real das gotas, aumentado para 2×2 para ser lido no jogo.
