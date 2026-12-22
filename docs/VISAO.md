# Visão: floresta mágica

**New Biomes Plux+** (`newbiomesplux`). Mod para Minecraft 1.21.1 (NeoForge) com um bioma novo: uma floresta noturna, azul e bioluminescente, pensada para
jogo furtivo. Este arquivo registra **só o que foi pedido**. O que aparece nas imagens e não foi dito em texto está
marcado como "visto no conceito". O que falta definir está em [Em aberto](#em-aberto). Propostas ainda não aprovadas
ficam em [ESBOCO.md](ESBOCO.md).

## Decisões tomadas

| Tema | Decisão |
| :--- | :--- |
| Mundo | O bioma fica no **Overworld** |
| Zona 2 | **Paredão** que desce da floresta até o vale |
| Altura das zonas | Zonas 1 e 2 **no nível da superfície** dos biomas em volta, sem subida para entrar; zona 3 **no subsolo**, um nível abaixo |
| Zona 1 | Larga (cerca de 160 blocos) e **quase plana**, só com irregularidades leves: cabem mais árvores, o jogador se perde e nenhum mob fica preso |
| Primeira etapa | Inclui a **árvore central** |
| Mod de stealth | **Opcional**: o bioma funciona sozinho e ganha integração se o outro mod estiver instalado |
| Raridade | O bioma **não precisa ser raro**; o que importa é sair íntegro, sem quebrar a experiência do jogador |
| Hora do dia | Dentro da floresta é sempre noite, só no visual |
| Copa da árvore | Os "olhos" e as pontas são intencionais. As pontas são **só de folhas**: o cristal fica no chão. Os olhos são cristais do chão embutidos na copa, dois pares, um de cada lado |
| Brilho da árvore central | A copa é o que mais brilha no vale e chama o jogador desde a borda: **luz por dentro da copa**, **traçados de luz roxos e azuis** sobre as folhas e **brilhos flutuando** em volta da coroa. Na etapa 2, **várias borboletas** voam em volta da coroa |
| Liberdade | O mod **nunca proíbe** recurso do jogador; só torna o atalho mais difícil |
| Baú vermelho | Depois de fechado e vermelho, **não abre e não quebra mais**. É a única exceção à regra de liberdade; antes disso, pode ser quebrado |
| Estrutura da partida | Duas fases: **exploração furtiva** e depois **fuga** |
| Cristal azul | **Não é um cubo**: nasce no chão como a ametista, em **quatro fases** (pequeno, médio, grande e adulto), e brilha. Só a fase adulta é coletável: solta o fragmento de celestina, na quantidade da ametista. As outras quebram sem soltar nada. Faz o som da ametista. Aparece em qualquer fase. É baixo como a ametista: o jogador sobe nele andando, sem pular |
| Ametista | A ametista do jogo aparece no chão do bioma, **rara**, em qualquer fase, até o aglomerado completo. Não brilha. **Não há bloco de ametista** no bioma, por isso o geodo de ametista não aparece |
| Nomes | A madeira é o **pau-roxo** (*Purpleheart*) e o cristal azul é a **celestina** (*Celestine*), os dois tirados da vida real (decidido em 2026-12-22) |
| Mobs do jogo | **Nenhum** nasce na superfície, nas zonas 1, 2 e 3. **Nas cavernas embaixo, nascem normalmente** (decidido em 2026-12-21) |

### Decisões da etapa 2

Fechadas com o autor em 2026-12-20 e 2026-12-21, nos blocos A e B da etapa 2 ([PLANO.md](PLANO.md#plano-da-etapa-2-a-floresta-viva)).

| Tema | Decisão |
| :--- | :--- |
| Plantas novas | Quatro, todas vistas nos conceitos 2 e 3: **flor-bulbo ciano** (hastes finas com bulbos brilhantes na ponta; brilha; floresta e vale), **tufo de flores brancas** (florzinhas pequenas; brilho fraco; floresta; **raro e sempre sozinho**, nunca dois perto um do outro), **flor roxa baixa** (rente ao chão; **não brilha**; floresta e vale) e **folhagem azul crespa** (em leque, como coral ou samambaia; não brilha; floresta) |
| Poças | Entram, no vale: água rasa sobre a **terra do vale**. Uma **flor flutuante brilhante** no centro, como nos conceitos 3 e 4, mas **rara**: poucas poças a têm. O fundo que brilhava saiu no bloco B |
| Cogumelos gigantes | Aparecem já na etapa 2, **fechados, como enfeite**: seis, um na ponta de cada raiz principal, no pé do paredão. **Médios, de 5 a 7 blocos**. **Não brilham** na ida; o brilho e o lançamento chegam na etapa 5, quando eles abrem |
| Borboleta | **Poucas na floresta** (zona 1) e **várias em volta da coroa da árvore central** (zona 3). O autor traz as referências no bloco D da etapa 2 |
| Sapo | No bloco F, o **sapo do jogo, azulado**, vive no bioma e participa do ecossistema dele: exceção à regra de não usar mob do jogo, pedida pelo autor. O que ele come fica para decidir lá |
| Vasos e tesoura | As plantas do bioma vão no **vaso** do jogo, e as que brilham continuam brilhando nele. Elas e a cortina das árvores **só soltam o item com tesoura**; com a mão, nada. O **solo azul** solta a terra azul, e o bloco inteiro só vem com toque suave |
| Minérios | Só o **lápis-lazúli** muda: é um pouco mais comum no fundo do bioma e, raramente, aparece no alto das cachoeiras, **só na zona 2**. Os outros nascem como em qualquer bioma |
| Azaleias | Podem nascer **só na zona 1**, com a mesma chance de qualquer bioma, em cima de uma caverna exuberante. Nunca nas zonas 2 e 3 |
| Embaixo da terra | **Sem névoa** e sem esporos: as cavernas do bioma são limpas como as do jogo |

## Referências

| Arquivo | Para que serve |
| :--- | :--- |
| [game_design.png](../game_design.png) | **Referência principal de game design**: as três zonas em anéis |
| [conceito-1](referencias/conceito-1-arvore-vista-da-floresta.png) | Árvore central vista de dentro da floresta |
| [conceito-2](referencias/conceito-2-zona1-floresta.png) | Zona 1, floresta fechada |
| [conceito-3](referencias/conceito-3-zona3-vale-raizes.png) | Zona 3, vale, raízes e árvore central |
| [conceito-4](referencias/conceito-4-zona2-borda-do-precipicio.png) | Zona 2, vista da borda do precipício |
| [ref-ruinas](referencias/ref-ruinas-atmosfera.png), [ref-cachoeira](referencias/ref-cachoeira.png) | Enviadas sem explicação (ver Em aberto) |
| [ref-fantasma-voxel](referencias/ref-fantasma-voxel.png), [ref-fantasma-translucido](referencias/ref-fantasma-translucido.png) | Referências do fantasma |

As quatro imagens de conceito são o **critério de chegada**: comparar o jogo com elas responde se o objetivo foi atingido.

## Direção artística

- Tudo é azul, escuro e bioluminescente. As cores do bioma são as das imagens de conceito.
- Blocos, plantas, folhas, madeira e mobs têm textura nova, dentro do padrão do Minecraft. Blocos e árvores existentes
  (carvalho, pinheiro, araucária) servem para estudar o padrão, não para copiar.
- A intenção é surpreender: levar os conceitos ao limite do que o jogo permite e depois refinar.

Cores medidas nas imagens de conceito (aproximadas; a paleta final ainda será aprovada):

| Uso | Cor |
| :--- | :--- |
| Sombras | `#141E27`, `#1C232D` |
| Céu noturno | `#263C5B` |
| Névoa e horizonte | `#253561`, `#2F4D79` |
| Grama e solo | `#154462`, `#1D4C6C` |
| Folhagem azul | `#0D325A` a `#2D5C92` |
| Folhagem roxa | `#1E1E41` a `#4A479D`, luz `#8E60B0` |
| Brilho (cogumelos, flores, insetos) | `#2B8EAD`, `#57C3DE`, `#5FE5EB` |
| Madeira | `#272A27`, `#4C3621` |

## Game design

O bioma é jogado se escondendo. Foi pensado para uso junto com o mod de stealth, porque os mobs são super hostis e o
jogador precisa não ser visto. **Todo bioma gerado tem as três zonas**, em anéis, com a árvore no centro.

A partida tem duas fases, para não ser algo comum nem enjoativo:

1. **Exploração e stealth**: atravessar as zonas 1, 2 e 3 sem ser visto e chegar ao baú.
2. **Fuga**: com o tesouro em mãos, fazer o caminho inverso (3, 2, 1) e sair do bioma, que se fecha contra o jogador.

### Guiar sem proibir

**O mod não pode limitar a criatividade do jogador.** O bioma é uma experiência guiada, com um caminho pré-definido, mas
quem quiser outro caminho pode usar os recursos que conquistou.

- Ir por baixo, voar com élitro e usar pérola do fim: **tudo funciona**.
- Proibido no design: "élitro não funciona aqui", "pérola não funciona aqui", "blocos embaixo da árvore são
  indestrutíveis". Isso quebra a imersão e a criatividade.
- O que pode: **obstáculos e consequências** que tornam o atalho mais difícil que o caminho guiado.
- Para quem não tem esses recursos, o caminho guiado precisa funcionar por completo.

Exemplos dados pelo autor:

| O jogador | O que acontece |
| :--- | :--- |
| Voa até o centro e pega o tesouro | Pode, e a partida segue |
| Quebra o baú em vez de abrir | Pode. A floresta se volta contra ele do mesmo jeito, a tela fica preta e os itens caem no chão. Com o inventário cheio, não há tempo de organizar: os fantasmas estão vindo |
| Monta funil, baús e carrinho por baixo | Mérito dele |

### Zona 1: floresta densa

- Anel externo. Mata fechada, com animais, insetos e cogumelos, tudo bioluminescente.
- Névoa pesada, azul-escura, que dificulta a visão.
- **O jogador enxerga luzes através da névoa**: cogumelos, folhas das árvores e borboletas batendo as asas.
- A luz chega ofuscada pela névoa. De longe, não dá para saber se vem de um bicho, de uma borboleta ou de um cogumelo.
- Os cogumelos soltam esporos: partículas azuis brilhando no ar por toda a floresta.

### Zona 2: precipício

- Anel em volta da zona 3.
- Da borda, o jogador olha para baixo e vê o precipício, a zona 3 e a árvore. **Descobrir como descer faz parte do jogo.**
- Visto no conceito: paredão de pedra com musgo e veios azuis, e cachoeiras.
- **Cachoeiras, pedido do autor:** robustas e grandiosas, com várias quedas, um lugar caprichado onde a água cai, plantas
  e pedras em volta, só com blocos do jogo. Ao olhar, o jogador já pensa em pular na água para ver o que tem lá embaixo.
- **Cores em volta da cachoeira, pedido do autor:** lá em cima, onde a água começa, junto das árvores, só o azul do
  bioma, com a grama azul, e pedra; nada verde nem marrom. Lá embaixo, no poço, pode ter blocos verdes e de outras
  cores.
- **Terra azul, pedido do autor:** um bloco novo, a terra do solo azul sem a grama, nas camadas de baixo do bioma e de
  enfeite na cachoeira.

### Zona 3: vale e árvore central

- Vale plano, em nível mais baixo que a zona 1.
- A única irregularidade são as raízes da árvore, em arco e parábola, com no máximo 4 blocos de altura.
- O jogador se esgueira entre as raízes para chegar à árvore.
- **Raízes, pedido do autor:** mais espalhadas e aleatórias, nenhuma com o formato de outra. Como as de verdade, ficam
  mais embaixo da terra e saem levemente do chão, formando **barricadas para o jogador se esconder** dos fantasmas. O
  que todas têm em comum é o arco em parábola. Primeiro o jogo tem que funcionar e ser divertido; a estética vem por
  cima. Embaixo dos arcos pendem as trepadeiras azuis que brilham, não raízes do jogo.
- Na árvore há um **baú do tesouro**, protegido pelos fantasmas.
- Visto no conceito: cristais, cogumelos e flores pelo vale.
- **Poças** pelo vale, de água rasa sobre a terra; em poucas, uma flor flutuante que brilha (etapa 2).
- **Cogumelos gigantes** fechados no pé do paredão, um na ponta de cada raiz principal (etapa 2). Na fuga, abrem e
  lançam o jogador (etapa 5).

### Árvore central

- Obrigatória em todo bioma gerado.
- Visto no conceito: tronco grosso e retorcido, copa azul e roxa com trepadeiras brilhantes pendentes, pontas de cristal
  e pontos de luz que lembram olhos.

### A fuga (ideia em desenvolvimento)

O que já foi pedido, na ordem em que acontece:

1. O jogador abre o baú, pega os itens e **fecha o baú**.
2. O baú muda de textura e fica vermelho. Tranca, não abre mais e fica inquebrável. Isso vale só **depois** de fechado.
3. O jogador ouve um **grito muito alto dos fantasmas**, feito para dar desespero.
4. Ao olhar para fora, os fantasmas estão **vermelhos** e correm atrás dele.
5. O bioma entra em colapso e vira uma prisão: mobs e floresta se fecham contra o jogador.
6. O jogador refaz o caminho pelas zonas 3, 2 e 1 e sai do bioma com o tesouro.

**A fuga não pode ser uma sentença de morte.** A estrutura do bioma deve facilitar a saída, e o jogador deve ter
caminhos, artifícios e ferramentas para escapar.

## Mobs

**Regra de processo: antes de gerar qualquer mob, parar e perguntar ao autor**, que tem referências.
Nenhum mob pode ser variação de um modelo que já existe no Minecraft.

### Fantasma de cogumelo (zona 3, perto da árvore)

**Aparência**
- Esqueleto fantasma tomado por um fungo: caveira, costelas à mostra e cogumelos saindo delas.
- Veste trapos: túnica rasgada que também cobre a cabeça. Não tem pernas.
- Tudo nele, inclusive roupa e cogumelos, é azul, translúcido e brilha forte no escuro, visível de longe.
- Emite um grunhido espectral que dá medo.

**Movimento**
- Flutua; não há animação de andar. Braços esticados para a frente.
- Parado: braços e cabeça se mexem um pouco e o corpo sobe e desce, de forma fluida.

**Comportamento**
- Não pode ser acertado e causa muito dano.
- É um pouco cego e um pouco surdo: demora a notar o jogador, mas enxerga de perto.
- Tem uma aura azul de poucos blocos. Ficar nela por 1 ou 2 segundos faz o fantasma detectar e perseguir o jogador.
- O jogador escapa distraindo o fantasma ou se escondendo nas raízes.
- Na fase de fuga fica vermelho, grita e persegue o jogador.

### Vida da zona 1

- Borboletas bioluminescentes, com modelo novo: poucas na floresta e várias em volta da coroa da árvore central.
- Animais e outros insetos, ainda sem definição: são decididos um de cada vez, no bloco F da etapa 2.
- Nenhum mob do jogo nasce na superfície do bioma, fora o sapo azulado do bloco F. Nas cavernas, nascem normalmente.

## O que não quero

- Mobs que sejam variações de modelos existentes ou modelos repetidos.
- Texturas reaproveitadas do jogo.
- Regras que desliguem itens ou ações do jogador dentro do bioma.

## Em aberto

**Mundo**
- Como se desce até a zona 3.
- O que pode haver atrás de uma cachoeira: algo elaborado, que instigue o jogador a descobrir e recompense a
  curiosidade. A primeira tentativa, uma gruta rasa com trepadeiras, saiu por ser pouco.

**Arte**
- O que aproveitar de `ref-ruinas` (construções de pedra, fogo, montanha).
- Nomes do bioma e do fantasma.
- Sons e música, além do grunhido (decididos no bloco G da etapa 2).

**Jogo**
- Loot do baú, e se ele se renova ou é individual por jogador.
- Se há mobs hostis na zona 1 ou só na zona 3.
- Quais animais e insetos vivem na zona 1 (decididos no bloco F da etapa 2).
- Como distrair o fantasma, quantos existem e quando ele desiste da perseguição.
- Se algo afeta o fantasma (poção, flecha, luz) ou se nada o atinge.
- Se esvaziar o baú por funil também acorda a floresta ou se o jogador sai sem ser notado.

**Fuga**
- Quais são os caminhos, artifícios e ferramentas que ajudam a escapar.
- Uma subida pelo paredão mais dinâmica que nadar pela cachoeira, que é lenta e pouco divertida. Por enquanto a
  cachoeira continua sendo a saída de emergência; o autor tem ideias para isso.
- Como a floresta se fecha, e se o terreno volta ao normal depois.
- O que encerra a fuga além de sair do bioma, e se existe limite de tempo.
- O que acontece com o tesouro e com o bioma se o jogador morrer.
- Se fechar o baú sem pegar nada também dispara a fuga.
- Se os fantasmas perseguem o jogador para fora do bioma.
- Como funciona com vários jogadores.
- Se a floresta volta a ser azul depois.
- O que acontece com itens que o jogador deixar dentro do baú ao fechar, já que ele não abre mais.
