# Esboço: como a floresta pode funcionar

**Tudo aqui é proposta**, para refinar em conjunto. O que foi pedido está em [VISAO.md](VISAO.md).
Os números são pontos de partida e mudam depois de jogar.

## A ideia central

> Na ida, o jogador aprende a floresta. Na volta, cada obstáculo que ele aprendeu vira ferramenta de fuga.

| Elemento | Fase 1: azul, silêncio | Fase 2: vermelho, fuga |
| :--- | :--- | :--- |
| Luzes na névoa | Confundem: bicho, cogumelo ou borboleta? | Dizem a verdade: **azul é saída, vermelho é perigo** |
| Raízes da árvore | Esconderijo: agachar atrás das lombadas, passar por baixo dos arcos | Barricadas no caminho: correr de uma para outra, até o paredão |
| Cachoeiras | Descida segura para o vale | Subida lenta, de emergência |
| Cogumelos gigantes no pé do paredão | Fechados, parecem decoração | Abrem e **lançam o jogador para cima do paredão** |
| Borboletas | Parte da confusão na névoa | As que continuam azuis voam para a saída |
| Esporo arremessável (item) | Distrai o fantasma | Atordoa o fantasma por alguns segundos |
| "Olhos" na copa da árvore | Dois pares de luz azul, quase decoração | Ficam vermelhos, visíveis do vale inteiro |

O jogador não precisa de tutorial: ele já passou por cada peça na ida.

**Guiar, nunca proibir.** O caminho guiado funciona sozinho, para quem chega sem recurso nenhum. Quem tem élitro, pérola
ou uma ideia melhor pode usar. O bioma responde com obstáculo e consequência, nunca com "isso não funciona aqui".

## O mapa

```
        zona 1                zona 2              zona 3
   floresta fechada          paredão       vale, raízes e árvore
                                                         .-~~~~~-.
  T  T T  T T  T  T T  T                               (   copa    )
 ######################|                                '-._| |_.-'
 ######################|  24 blocos        _     _        | |
 ######################|                 _/ \___/ \___    | |
 ######################|___poça__________________________/   \___
 |                     |        |                             |
280                   120       96                            0   blocos até o centro
```

- As proporções vêm do `game_design.png`. A zona 1 foi dobrada a pedido do autor. O bioma tem cerca de 560 blocos de diâmetro, com borda irregular.
- **Ida:** atravessar o vale agachado leva cerca de 75 segundos.
- **Volta:** do baú à borda são 280 blocos, 50 segundos em linha reta correndo. Com curvas e paredão, 75 a 110 segundos.
- **Árvore:** 64 blocos de altura, copa com raio 34. A copa passa da borda do paredão, como no conceito 4.
- **Seis raízes principais** saem da árvore e terminam no pé do paredão, quase sempre enterradas, aflorando em lombadas e
  arcos de até 4 blocos. Entre elas, raízes menores e ramos espalham esconderijos pelo vale todo. **Cada raiz principal
  é uma rota de fuga**: na ponta dela há um cogumelo gigante e, acima, o começo de uma trilha na floresta.

## Fase 1: exploração

1. **Entrada.** A noite cai em poucos segundos, mesmo de dia. A névoa fecha a cerca de 30 blocos e só os halos passam.
2. **Floresta.** Quanto mais longe a luz, maior e mais difusa. De perto, ela encolhe e revela o que é.
3. **Borda.** A névoa abre de uma vez e a árvore aparece inteira. É a grande imagem do bioma.
4. **Descida.** Pular na cachoeira certa, ou achar outro jeito.
5. **Vale.** Ir de raiz em raiz, evitando as auras dos fantasmas.
6. **Tronco.** Uma câmara aberta para o vale, com mais de uma saída. Do baú já se vê o lado de fora.

## A virada

1. O jogador fecha o baú. **Todas as luzes do bioma se apagam.** Um segundo e meio de escuro e silêncio.
2. O grito.
3. As luzes voltam **vermelhas**: baú, olhos da árvore, névoa, cogumelos, fantasmas.
4. Um segundo depois, uma trilha de luzes **azuis** acende sobre a raiz mais próxima da saída.

O apagão também resolve um problema técnico: esconde o instante em que o jogo redesenha os blocos em vermelho.

## Fase 2: a fuga

O colapso é um **anel que cresce a partir da árvore**. Dentro dele, a névoa vermelha é densa, espinhos fecham a passagem
e os fantasmas são muitos. À frente dele, o caminho ainda está aberto. Os espinhos atrasam, mas podem ser quebrados, e
élitro e pérola continuam funcionando na fuga.

| Quem | Velocidade (blocos por segundo) |
| :--- | :--- |
| Jogador correndo | 5,6 |
| Fantasma vermelho | 5,0 |
| Anel do colapso | 4,5 |
| Jogador andando | 4,3 |

Quem corre sempre vence. Quem para ou erra o caminho sente a pressão.

**Regras para ser justo**
- Nenhum item é desligado. Quem guardou um élitro para a volta foi esperto.
- O colapso fecha o que ficou **atrás**, nunca o caminho à frente.
- Há sempre pelo menos duas rotas abertas.
- O anel fere e atrasa, mas não mata na hora. O fantasma vermelho bate mais fraco que o azul e espera entre os golpes.
- As luzes azuis também **pulsam na direção da saída**, para quem não distingue bem as cores.

**O fim.** Ao cruzar a borda, o som corta, a névoa abre e os fantasmas param no limite, olhando. O céu real volta.

**Depois.** Os espinhos somem e o terreno volta ao normal. Nada é destruído de verdade. A floresta volta a ser azul, e
o baú fica vermelho e trancado para sempre: cada floresta dá um tesouro.

## Atalhos: permitidos, com um preço

Nada é bloqueado. O mundo só reage, e o caminho guiado continua sendo o mais confortável. Os preços marcados com * são
proposta minha e dá para tirar qualquer um deles.

| Atalho | Funciona? | O preço |
| :--- | :--- | :--- |
| Quebrar o baú | Sim | A floresta acorda na hora e a tela fica preta por mais tempo que na virada normal*. Os itens caem no chão, e é preciso juntá-los no escuro com os fantasmas a caminho |
| Explodir o baú | Sim | O mesmo, e a explosão pode destruir parte dos itens, como no jogo normal* |
| Cavar por baixo do vale | Sim, com blocos e velocidade normais | Quebrar blocos perto de um fantasma faz barulho e pode chamá-lo* |
| Voar com élitro | Sim | Nenhum no ar. Pousar perto de um fantasma vale como entrar na aura dele |
| Pérola do fim | Sim | O dano normal da pérola. O som da chegada pode chamar um fantasma próximo* |
| Funil e carrinho por baixo | Sim | Nenhum. A montagem já é o desafio |
| Construir por cima | Sim | Nenhum além do tempo e do risco de ser visto |

**Morrer na fuga:** a fuga acaba e os itens caem no lugar, como no jogo normal.

## Custos e riscos

| Parte | Dificuldade | Motivo |
| :--- | :--- | :--- |
| Halos através da névoa | Alta | O jogo apaga a luz na névoa; será um desenho próprio, com limite de quantidade |
| Três anéis no Overworld | Alta | O jogo não garante a forma de um bioma; será uma geração própria |
| Árvore central | Alta | Passa de 60 blocos de largura; cada pedaço de mapa gera só a sua parte |
| Noite local | Média | Só visual; para o servidor continua sendo dia |
| Tudo ficar vermelho | Média | Barato se as luzes nascerem recoloríveis, caro se for adaptado depois |
| Floresta se fechando | Alta | Mudar muitos blocos trava o servidor; só perto do jogador e de forma reversível |
| Fantasma translúcido | Média | Partes transparentes sobrepostas somem em certos ângulos; exige cuidado no modelo |
| Shader packs | Aberto | Os halos são feitos para o jogo sem shader; com shader podem não aparecer |

## Etapas

| # | Etapa | Conteúdo | Opus 5.5 |
| :--- | :--- | :--- | :--- |
| 1 | **O lugar** | Terreno, árvore central, cores, noite, névoa e halos. Detalhada em [PLANO.md](PLANO.md) | High e Extra High, por tarefa |
| 2 | **A floresta viva** | Mais plantas, vaga-lumes, borboletas, outros bichos e sons. Detalhada em [PLANO.md](PLANO.md#plano-da-etapa-2-a-floresta-viva) | High e Extra High, por bloco |
| 3 | **O fantasma** | Modelo, aura, detecção e integração com o mod de stealth | Extra High |
| 4 | **O tesouro** | Câmara, baú e loot | High |
| 5 | **A virada e a fuga** | Estado vermelho, cogumelos que lançam, trilha azul e colapso | Extra High |

## O que a fuga exige já na etapa 1

- Raízes que chegam ao pé do paredão, com barricadas pelo caminho.
- Três cachoeiras com poça, para descer e subir desde o começo.
- Seis trilhas menos densas na floresta, uma acima de cada raiz.
- Câmara vazia no tronco, com mais de uma saída.
- Todo bloco do bioma quebra no tempo normal do seu tipo, inclusive a árvore central e o chão embaixo dela.
- Camada de brilho recolorível em todo bloco luminoso, para o azul virar vermelho sem criar blocos novos.
