# Plano da etapa 1: o lugar

**New Biomes Plux+**, `modid` `newbiomesplux`. Blocos A a E concluídos, com o relevo, os halos, a névoa, as
texturas, a noite local, as árvores da floresta, o cristal, a árvore central, as raízes e as cachoeiras aprovados pelo
autor no jogo (seções 3 e 4). As raízes e as cachoeiras estão na segunda versão, pedida pelo autor: raízes enterradas
que afloram como barricadas, e cachoeiras maiores, com várias quedas, num anfiteatro de rocha com plantas e pedras do
próprio jogo. O bloco F está concluído: os dez critérios estão medidos e cumpridos ([medição](#medição-do-bloco-f)).
O critério 8 passou a contar o custo dos halos em tempo por quadro, e não em parte dos quadros por segundo; o autor
aprovou o critério novo e a medição. **A etapa 1 está concluída**; a próxima é a 2, [planejada abaixo](#plano-da-etapa-2-a-floresta-viva).
No bloco D, direção de arte, paletas e texturas estão publicadas no mod ([inventário](texturas/README.md)). A cortina e o cogumelo têm a luz em degradê, desenhada em
cor. O cristal azul não é mais um cubo: são quatro blocos, um por fase (broto pequeno, médio, grande e aglomerado), que
crescem em qualquer face como a ametista e nascem no chão da floresta e do vale, também embaixo das copas. A ametista do
jogo também nasce no chão da floresta e do vale, rara e em qualquer fase, e o geodo de ametista saiu da floresta.

**Objetivo:** criar um mundo novo, usar `/locate biome`, andar até a floresta e reconhecer os quatro conceitos no jogo.
Sem mobs, baú, fuga nem itens próprios. A visão está em [VISAO.md](VISAO.md) e as etapas seguintes, em
[ESBOCO.md](ESBOCO.md).

## Premissas confirmadas

| # | Premissa | Se mudar |
| :--- | :--- | :--- |
| P1 | Dentro da floresta é **sempre noite**, só no visual; o resto do mundo segue normal | Sai a tarefa 7, e de dia o bioma perde quase todo o brilho |
| P2 | Pontas e "olhos" na copa são intencionais. As pontas são de folhas e os olhos, de cristal | Somem um detalhe da árvore e quatro cristais |
| P3 | A floresta não é rara: uma por célula de 1.024 blocos, com várias tentativas de achar um lugar onde ela caiba **inteira** | Ajuste de um número |
| P4 | Nenhum bloco ou regra do bioma impede cavar, voar, usar pérola ou construir | Contraria a visão |

## O que entra e o que fica fora

**Entra:** três zonas com relevo, árvore central com raízes, uma árvore de floresta, uma planta (cogumelo azul),
cachoeiras, céu, névoa, halos e esporos. Nas três zonas, a grama baixa e a samambaia do jogo, de 1 bloco, tingidas de
azul pela cor do bioma: a grama na densidade da planície, a samambaia mais rara. Nenhuma planta de 2 blocos.

**Fica fora:** mobs, baú e loot, grito e fase vermelha, cogumelos que lançam, outras plantas, pedra
própria no paredão (usa pedra e musgo do jogo), sons e integração com o mod de stealth.

### Blocos novos

Cada um existe como bloco no inventário criativo, para testar. Nenhum outro item é criado.

| Bloco | Uso | Luz |
| :--- | :--- | :--- |
| Solo azul | Superfície das zonas 1 e 3 | 0 |
| Tronco | Árvore da floresta, árvore central e raízes | 0 |
| Folhas azuis | Copas | 0 |
| Folhas roxas | Copas | 0 |
| Cortina luminosa | Trepadeira pendente das copas | 9 |
| Cristal azul, em quatro fases | Chão da floresta e do vale; olhos da árvore central | 4, 6, 8 e 10, crescendo com a fase |
| Cogumelo azul | A planta da etapa | 7 |
| Folhas com veios de luz, azuis e roxas | Traçados de luz na copa da árvore central | 8 |

Além deles, a **luz da copa** (`canopy_light`), sem item: a luz invisível do jogo, nível 15, mas que cede como o ar.
A do jogo segura explosão como rocha-matriz e trava pistão, e ninguém veria por quê (bloco F, critério 3).

Todo bloco luminoso tem a camada de brilho separada e recolorível, para a fase vermelha da etapa 5. A camada é cinza,
desenhada por cima da base com luz cheia, e o cliente a tinge com a cor de cada bloco (`GlowColors`). Os esporos seguem
a mesma regra.

## Medidas

Todas ficam em um único arquivo de constantes. Raios contados a partir do centro, em blocos.

| Medida | Valor |
| :--- | :--- |
| Vale (zona 3) | 0 a 96 |
| Paredão (zona 2) | 96 a 120, com a parede entre 112 e 116 |
| Floresta (zona 1) | 120 até a borda, irregular entre 272 e 288: cerca de 160 de largura |
| Altura do chão nas zonas 1 e 2 | A do terreno em volta, com ondulação de 1 bloco |
| Profundidade do vale | 24 abaixo da superfície |
| Encontro com o relevo natural | Os últimos 48 antes da borda |
| Árvore central | 64 de altura, tronco com raio 8, copa com raio 34. O resto da árvore é proporção destas três medidas |
| Raízes | 6 até o pé do paredão, mais curtas entre elas e ramos. Quase tudo enterrado: afloram em lombadas de 1 a 3 e em arcos de 4 com vão livre de 2 |
| Esconderijo | De quase todo o vale, uma raiz de 2 ou mais a até 12 blocos; de nenhum ponto a mais de 30 |
| Cachoeiras | 3, perto da ponta de raízes alternadas, 8 blocos atrás do pé do paredão. Queda principal de 7 de largura, poço de até 4 de fundo |
| Árvore da floresta | 14 a 20 de altura, copa com raio de até 7 |

Um ruído suave desloca as bordas em até 4 blocos, para nada parecer desenhado com compasso.

## Como funciona

### 1. Onde fica cada floresta

Uma classe de localização divide o mundo em células de 1.024 blocos e, a partir da seed, tenta até 384 centros por
célula, porque rios, mares e morros reprovam quase todos os lugares. Entre 20% e 25% das células têm floresta.
O centro fica a pelo menos 304 blocos da beira da célula. Por isso duas florestas nunca se encostam nem se cortam.
Nenhuma nasce em cima do ponto inicial do mundo.

O centro só vale se, em 32 pontos na borda, o terreno variar no máximo 18 blocos, no máximo 8 pontos caírem na água
(um rio pode cruzar, mas não é um litoral) e não houver morro encostado. Se nenhuma tentativa servir, a célula fica sem
floresta: melhor não ter do que sair quebrada. **A altura das zonas 1 e 2 é a mediana desses pontos**, sem altura mínima.
O resultado fica em cache seguro para várias threads.

A altura desses pontos é a **estimada** pelo jogo, antes de cavernas. Ela costuma errar poucos blocos e custa 4 µs, contra
2 ms da altura exata.

Todo o resto (bioma, relevo, árvore) pergunta a essa classe. Por isso qualquer pedaço do mapa calcula a sua parte
sozinho, em qualquer ordem, e **as três zonas sempre saem completas**.

### 2. Bioma

- São **três biomas internos**, um por zona. O jogo já envia o bioma ao cliente, então névoa, cor e plantas por zona
  funcionam sem rede própria.
- O Overworld não aceita biomas de mod por dados sem substituir a lista inteira. Um mixin em `MultiNoiseBiomeSource`
  devolve os nossos dentro do círculo e não interfere fora dele. Ele também os inclui na lista de biomas possíveis,
  para `/locate` e a decoração funcionarem.
- O mixin só age no Overworld. O Nether usa a mesma classe.

### 3. Relevo

- Um *carver* próprio remodela cada chunk inteiro de uma vez. Não precisa de mixin.
- **O jogador entra andando.** As zonas 1 e 2 seguem a altura do terreno em volta, e só o vale fica abaixo da superfície.
  Na zona 1 quase todo degrau tem 1 bloco, sem água nem boca de caverna, para nenhum mob ficar preso.
- Ele roda depois do relevo natural e antes da decoração dos vizinhos, então não corta árvores já geradas.
- Corta acima e preenche abaixo da altura desejada, tapa cavernas perto da superfície e marca a área como já escavada,
  para as cavernas do jogo não furarem o paredão nem o vale.
- O jogo escolhe o carver pelo bioma do canto do chunk, que pode estar fora da floresta. Por isso um *biome modifier* põe
  o nosso em todos os biomas do Overworld, sempre por último. Fora da floresta ele não faz nada.
- Um rio ou mar que encosta na floresta para na borda, com a margem no nível da água.
- Vilas e outras estruturas que tocariam o chão remodelado não são geradas. O comando `/place` continua livre.
- O relevo só é moldado na geração. Depois disso são blocos comuns: o jogador cava, constrói e explode à vontade.
- **Cachoeiras**, feitas como as de verdade: rocha dura em cima, um poço cavado onde a água bate, e a rocha em volta
  gasta num anfiteatro. Só blocos do jogo.
  - A queda fica 8 blocos atrás do pé do paredão, no fundo de um anfiteatro que se abre para o vale e encontra o
    paredão dos dois lados, siga ele para onde for.
  - Um riacho sai da floresta, com um degrau de 1 bloco no caminho, e se alarga até a borda.
  - **Queda principal:** 7 de largura, inteira da borda até o fundo do poço. O entalhe segue o eixo mais próximo da raiz,
    para a água sair reta.
  - **Segunda queda**, separada da principal por uma coluna de rocha: cai numa bacia na metade do paredão e dali para o
    poço. Do outro lado, um fio d'água brota de uma fonte na rocha.
  - **Poço** de 4 de fundo onde a água cai, mais raso nas bordas, com cascalho embaixo da queda e argila na beira. Um
    riacho escoa o poço para o vale.
  - **Em volta, lá embaixo:** pedras com musgo, samambaias e capim com a cor azul do lugar, terra azul, trepadeiras e
    líquen brilhante na rocha, pepinos-do-mar que acendem o fundo do poço e da bacia, plantas aquáticas, vitórias-régias
    e folhas-gotejantes na beira. Nada duro nem flutuando onde o jogador cai.
  - **Lá em cima, junto das árvores:** só azul e pedra. Solo azul e terra azul, capim e samambaias azuis, cascalho,
    argila e pedra no riacho, pedras sem musgo, e a rocha sem musgo nos 3 blocos de baixo da borda, em todo o paredão.
  - A água já sai como o jogo a deixaria depois de correr, então aparece de longe e não se espalha: toda água parada tem
    rocha ou água dos lados, e toda água que corre tem água embaixo. Um teste roda as regras da água em cada bloco e
    confere que nada muda e que cada planta, pedra e trepadeira se sustenta onde está.
- **Descer e subir pela cachoeira.** Quem pula da borda cai no poço. Para voltar, nada para cima na queda principal,
  segurando o pulo, e sai na rocha ao lado do riacho.

### 4. Árvore central

- Uma estrutura comum alcança 8 chunks e não é necessária aqui. A árvore é uma **lista de formas** (tronco, galhos,
  raízes, copa) calculada uma vez a partir da seed, e cada chunk desenha só o pedaço que cai nele.
- O tronco são cinco feixes torcidos em volta de um miolo, abertos no pé como sapopemas, e ele inclina um pouco. Do alto
  dele saem os galhos, quase horizontais, um para cada parte da copa.
- A copa é oca, com casca de 2 a 3 blocos, para não pesar. As folhas não apodrecem. São três andares de bolos: uma
  roda larga, uma menor em cima e dois bulbos no topo, cada um com duas pontas de folhas. Folhas roxas por cima e azuis
  por baixo, como nos conceitos. As cortinas pendem em fios, cheias na borda da copa e ralas embaixo do meio dela.
- **Olhos:** dois pares de cristais embutidos na copa, um par em cada bulbo, olhando para lados opostos.
- **A copa chama o jogador.** Da borda do vale ela é a coisa mais brilhante do lugar, como nos conceitos:
  - **luz por dentro:** a luz da copa, invisível como a do jogo, a cada 3 blocos, logo por dentro da casca de folhas, para o
    roxo e o azul aparecerem à noite;
  - **traçados de luz:** linhas sinuosas de folhas com veios de luz, um fungo luminoso que corre sobre as folhas,
    roxas nas folhas roxas e azuis nas azuis. A camada de brilho é neutra e o jogo a tinge, então fica vermelha na fuga;
  - **brilhos:** pontos azuis e roxos que sobem da copa, piscam e se apagam. O cliente os cria em volta dos traçados até
    onde os halos de longe alcançam, e cada um leva um halo pequeno.
- No tronco há uma câmara vazia de 5×5, com 4 de altura, reservada para o baú. Duas saídas retas de 3 de largura, em
  lados opostos e entre raízes, deixam ver o vale lá de dentro.
- **Raízes**, como as de árvores grandes de verdade: grossas e altas junto ao tronco, como sapopemas, afinando rápido,
  depois correndo logo abaixo da superfície e se ramificando. Cada uma cresce num caminho sinuoso próprio, desviando das
  outras, e a sequência de alturas é sorteada raiz a raiz, então nenhuma se parece com outra:
  - trechos enterrados, trechos rentes ao chão, **lombadas** de 1 a 3 blocos, que servem de barricada para o jogador se
    agachar atrás, e **arcos** de 4 de altura com vão livre de 2 para passar agachado por baixo, a marca de todas elas;
  - seis vão até o pé do paredão, três delas até a margem de um poço de cachoeira, e cada uma tem pelo menos um arco;
    mais curtas saem do tronco entre elas, longe das saídas da câmara;
  - ramos procuram as partes do vale onde ainda não há onde se esconder, como raízes procuram terra nova: o vale é
    semeado de pontos, e a raiz mais próxima manda um ramo até cada ponto sem cobertura, aflorando numa lombada lá;
  - ao longo de cada raiz há onde se esconder a cada 20 blocos no máximo, e embaixo de alguns arcos pende uma gota
    luminosa;
  - nenhuma raiz entra na cachoeira, a não ser no riacho e na margem, e o vale continua todo andável, sem canto fechado.

### 5. Árvore da floresta e cogumelo

- Tronco 2×2 com galhos curtos, copa azul ou roxa e cortinas luminosas, como no conceito 2.
- Copas próximas, para fechar a mata, com seis trilhas menos densas, uma acima de cada raiz.
- O cogumelo aparece em grupos na floresta e espalhado no vale. No vale, cogumelos, cristais e ametista procuram o chão
  também embaixo da copa da árvore central.
- Grama baixa e samambaia cobrem o chão das três zonas, também embaixo das copas, depois dos cogumelos e cristais, para
  não tomar o lugar deles.

### 6. Névoa

| Zona | Começa | Fecha |
| :--- | :--- | :--- |
| Floresta | 2 | 32 |
| Paredão | 48 | 192 |
| Vale | 24 | 160 |

- Distância e cor vêm dos eventos `ViewportEvent.RenderFog` e `ComputeFogColor`. A cor parte de `#253561`.
- A passagem de uma zona para outra é gradual. Entrando, a névoa engrossa ao longo de uns 48 blocos. Rumo ao vale, ela
  começa a abrir uns 36 blocos antes da borda e chega aberta nela, para o fundo e a árvore já aparecerem e o buraco não
  parecer sem fundo. Entre o paredão e o vale, a passagem leva 16 blocos. Depois de um teletransporte, leva cerca de um
  segundo e meio para assentar.
- **Embaixo da terra não há névoa.** Ela começa a sumir com 4 blocos de chão acima do jogador e some de vez com 12, onde
  começam as cavernas: ali valem a névoa e a distância de visão do jogo, e não há esporos.
- A distância de visão do jogador limita tudo: ver a árvore inteira da borda exige 10 chunks (medido no bloco F).

### 7. Noite local

- Um mixin em `ClientLevel` leva a hora **vista pelo jogador** para a noite em cerca de 3 segundos ao entrar, e devolve
  ao sair. Céu, estrelas, lua e claridade acompanham.
- À noite o jogo escurece a cor do céu do bioma até o preto. O mesmo mixin corrige para `#263C5B`.
- O servidor não muda: plantações, camas e mobs seguem o horário real. O relógio do jogador mostra noite lá dentro.

### 8. Halos e esporos

- O cliente procura blocos luminosos até 48 blocos do jogador, em fatias por tick, e desenha um halo em cada um. Uma luz
  nova leva até meio segundo para ganhar o seu.
- Cada halo é uma esfera de ar iluminado. Um shader soma a luz entre o olho e o que estiver desenhado em cada ponto da
  tela. Por isso troncos e terreno tapam o halo, e o chão o corta com suavidade. A luz se soma sem estourar para o branco.
- **Quem abre o halo é a névoa.** No ar limpo ele é pequeno e fraco; onde a névoa esconde o bloco, é maior e difuso. No
  vale as luzes são pontos nítidos, como nos conceitos 3 e 4, e o clarão só existe na floresta.
- De longe, luzes vizinhas da mesma cor viram um halo só. Cegueira, escuridão, lava e neve fofa escondem os halos.
- Limite de 400 halos, com os mais próximos primeiro. O jogador pode reduzir na configuração, e 0 desliga. Passando do
  limite, o alcance encolhe. Com as copas e a árvore central, o pior caso medido é de 41 luzes a até 24 blocos (ver
  Riscos).
- A cor do halo fica separada da textura do bloco, para a fase vermelha.
- Os esporos usam a partícula de ambiente do próprio bioma, com textura nova.
- **Halos de longe.** Os traçados da árvore central também têm halo além dos 48 blocos, até 192, para a copa brilhar
  através da névoa vista da borda. Cada halo de longe vale por um cubo de 8 blocos, e eles têm uma cota própria de um
  quarto do limite, para as luzes perto do jogador não os tirarem da tela. Entram aos poucos onde os de perto terminam.
  No fundo da floresta brilham com um terço da força, e crescem junto com a névoa que abre rumo ao vale, até a força toda
  na borda e no vale. As outras luzes não mudam.

## Tarefas

Cada uma termina com algo que dá para ver ou medir.

| # | Tarefa | Pronto quando | Modelo |
| :--- | :--- | :--- | :--- |
| 1 | Projeto: `shell.nix`, Gradle, `git init`, mod vazio. Sem a biblioteca de animação nem as verificações de pose do outro mod. Sodium, Lithium e FerriteCore só em desenvolvimento | O jogo abre com o mod na lista | Opus 5.5 High |
| 2 | Localização das florestas, com testes automáticos | Mesma seed dá os mesmos centros, em qualquer ordem | Opus 5.5 Extra High |
| 3 | Três biomas e o mixin | `/locate biome` acha a floresta e F3 mostra as três zonas em anéis | Opus 5.5 Extra High |
| 4 | Relevo, ainda com blocos do jogo | Vista de cima: três zonas completas, sem buracos nem emendas entre chunks | Opus 5.5 Extra High |
| 5 | **Halos, com blocos provisórios.** Vem cedo por ser o maior risco | Luzes visíveis além da névoa, com Sodium ligado | Opus 5.5 Extra High |
| 6 | Paleta e texturas pelo kit de arte | O autor aprova a direção, a paleta e cada textura | Opus 5.5 High |
| 7 | Névoa, cor do céu e noite local | Ao meio-dia, entrar escurece e sair clareia, sem salto | Opus 5.5 High |
| 8 | Árvore da floresta, cogumelo e esporos | Comparação com o conceito 2 | Opus 5.5 High |
| 9 | Árvore central, raízes e cachoeiras | Comparação com os conceitos 1, 3 e 4 | Opus 5.5 Extra High |
| 10 | Ajuste fino e medição | Todos os critérios abaixo | Opus 5.5 High |

O autor confere no jogo ao fim das tarefas 4, 5, 8 e 9.

`./gradlew test` gera mundos de verdade, sem abrir janela, e confere em 5 seeds as três zonas e se dá para andar por
99,5% da zona 1 sem degrau de 2 blocos, e o terreno de fora igual ao
do jogo sem o mod. Nas mesmas 5 seeds confere a árvore: altura, largura da copa, câmara vazia com saídas para dois lados,
um arco com vão livre em cada raiz que chega ao paredão, raiz com no máximo 4 de altura longe do tronco, cobertura de
raízes em pelo menos 85% do vale a até 12 blocos e em todo o vale a até 30, o vale todo andável a partir da câmara, e as
três cachoeiras com água sem falha do fundo do poço à borda, bacia e rocha para sair no alto. Com `NBP_PICTURES`,
o teste também desenha o mapa da cobertura de cada seed.

O mesmo `./gradlew test` confere os critérios 3, 5 e 6. Um jogador sem janela, em sobrevivência, cava em cada zona,
atravessa o tronco e passa por baixo dele, constrói, explode TNT, joga pérola e plana de élitro, e cada bloco do mod quebra
e resiste a explosão como o do jogo que ele representa (`FreedomTest`). A névoa e os chunks desenhados são calculados
como o cliente faz, sobre os biomas de um mundo de verdade (`ForestViewTest`). O critério 7 leva 6 minutos e depende do
relógio, então só roda quando pedido: `NBP_MEASURE=1 ./gradlew test --tests '*GenerationCostTest' --rerun`.
O critério 8 é medido no jogo, parado diante da cena, com `/newbiomesplux halometer`. O comando desliga e liga os halos
em turnos de 8 segundos durante um minuto e diz no chat quanto eles custam, em milissegundos por quadro. Durante a medição ele tira o limite de
quadros e a sincronia vertical, e depois os devolve.

`NBP_PICTURES=<pasta> ./gradlew test --tests '*ForestPicturesTest' --rerun` desenha a árvore de uma seed (`NBP_SEED`,
1 se faltar) dos pontos de vista dos conceitos, de dia e à noite, mais as raízes na altura dos olhos e do alto, uma
cachoeira de frente, dos lados, da borda e de cima, junto do riacho, um mapa visto de cima e um corte lateral. É um
desenho simples, sem halos nem luz suave: serve para conferir forma e escala, não acabamento.

Provisório: pedra e musgo do jogo no paredão, e nenhum mob nos três biomas. Embaixo do solo azul fica a terra azul
do mod (bloco `blue_dirt`), com textura aprovada. As texturas
aprovadas ficam no próprio mod; o pacote de rascunho `run/resourcepacks/arte-rascunho` serve só para conferir peças
novas antes da aprovação. A densidade das árvores (5 tentativas por
chunk), a das cortinas, a dos esporos e a dos cristais (uma mancha a cada 2 chunks, cerca de 1 cristal por chunk) são
primeiras escolhas, para ajustar olhando.

O Sodium é carregado de `run/mods`, para onde o Gradle o copia. Pelo caminho comum de dependências ele aparecia na lista
de mods sem estar ativo. O servidor de desenvolvimento usa `run/server`.

### Quando trocar de nível

| Bloco | Tarefas | Opus 5.5 | Motivo | Parada |
| :--- | :--- | :--- | :--- | :--- |
| A | 1 | High | Adapta um projeto que já funciona | Não |
| B | 2 a 4 | **Extra High** | Geração do mundo: um erro aqui compromete o resto | Conferir no jogo |
| C | 5 | **Extra High** | Halos na névoa, o maior risco técnico | Conferir no jogo |
| D | 6 a 8 | High | O que mais conta é o autor olhar e ajustar | Aprovar texturas; conferir no jogo |
| E | 9 | **Extra High** | Geometria grande, dividida entre chunks | Conferir no jogo |
| F | 10 | High | Medir e corrigir | Critérios de aceitação |

Se uma tarefa em High falhar duas vezes no "Pronto quando", passar para Extra High.

## Critérios de aceitação

1. Em 5 seeds, toda floresta encontrada tem as três zonas e a árvore.
2. **Caminho guiado:** dá para descer ao vale e voltar à floresta em modo sobrevivência, sem itens, pela cachoeira.
3. **Liberdade:** nas três zonas, cavar até embaixo da árvore, voar com élitro, usar pérola do fim, construir e explodir
   funcionam como em qualquer bioma.
4. Dá para atravessar o vale de raiz em raiz, agachado atrás das lombadas, e passar agachado por baixo dos arcos.
5. Na floresta, um cogumelo a 40 blocos aparece só como um brilho difuso.
6. Da borda, com 12 chunks de visão, a árvore aparece inteira.
7. Gerar a floresta leva no máximo 25% mais tempo que gerar uma floresta comum.
8. Ligar os halos custa no máximo 1 ms por quadro no computador do autor, com o limite de halos cheio. É 6% de um
   quadro a 60 FPS e 12% a 120. Conta o tempo, e não a parte dos quadros por segundo: o medidor tira o limite de
   quadros, e a milhares de FPS um custo de décimos de milissegundo já passaria de 10%.
9. Fora da floresta, relevo e biomas são idênticos aos da mesma seed sem o mod. Árvores e minérios podem mudar de
   lugar, porque o jogo sorteia a decoração pela lista completa de biomas.
10. Servidor dedicado inicia sem erro.

### Medição do bloco F

| # | Como | Resultado |
| :--- | :--- | :--- |
| 1, 2, 4, 9 | Blocos B a E | Cumpridos |
| 3 | `FreedomTest`, seed 1 | Cumprido. Todo bloco do mod quebra no mesmo tempo, com cada ferramenta, e resiste a explosão como o do jogo. Duas correções: o solo azul tinha a dureza da terra (0,5) e passou à da grama (0,6); a luz invisível da copa segurava explosão e travava pistão, e virou a luz da copa. Da rocha-matriz ao céu, nada é inquebrável nem obstáculo invisível. TNT abre cratera nas três zonas, no tronco, sobre a copa e dentro dela. A pérola leva quem a joga na floresta, da borda ao vale e contra o tronco. O élitro atravessa a floresta inteira pelo alto e desce da borda ao vale |
| 5 | `ForestViewTest` e `HaloTest`, 5 seeds | Cumprido. No fundo da floresta a névoa fecha em 32 blocos, então o cogumelo a 40 some. O halo dele continua a aparecer, com cerca de 3 blocos de raio, 3,3 vezes o do ar limpo |
| 6 | `ForestViewTest`, 5 seeds, 16 pontos da borda | Cumprido. A árvore inteira cabe em 10 chunks de visão, nada dela passa do fim da névoa, e o terreno não esconde nenhum bloco do contorno. A névoa da borda ainda cobre muito: 52% a 70% no meio da árvore e até 96% nas folhas mais distantes. Por isso a copa de trás aparece sobretudo pelos halos de longe |
| 7 | `GenerationCostTest`, 3 seeds, 1.129 chunks cada | Cumprido. A floresta mágica levou 8% menos tempo que a área mais coberta de floresta comum perto do spawn, que é de 29% a 65% floresta: +2%, −9% e −16% por seed |
| 8 | `/newbiomesplux halometer 5`, na floresta da seed do mundo de teste, RX 7600, 1880×1016, 12 chunks, Sodium | Cumprido. Na borda, a 124 blocos do centro olhando a árvore: +0,07 ms (3.480 FPS sem halos, 2.762 com). No fundo da floresta, a 200 blocos: +0,07 ms (3.405 e 2.790). No vale, sob a copa: +0,08 ms (3.077 e 2.518). As três cenas com o limite cheio, 500 halos. É 0,5% de um quadro a 60 FPS e 1% a 120. Em parte dos quadros sem limite deu de 18% a 21%, o que reprovava a primeira versão deste critério, de 10% dos quadros por segundo. Critério novo e medição aprovados pelo autor |
| 10 | `./gradlew runServer`, com o EULA aceito pelo autor | Cumprido. O servidor subiu em 4 s e desligou salvando, sem erro do mod |

## Riscos

| Risco | Sinal | Saída |
| :--- | :--- | :--- |
| Halos pesados ou incompatíveis com Sodium | Queda de quadros na tarefa 5 | Resolvido no bloco C com Sodium ligado: 0,03 ms por quadro na mata atual e 0,16 ms com 400 halos, em 1080p na RX 7600. A árvore central tem cerca de 2.000 blocos de cortina e 2.700 de traçados, mas no máximo 41 luzes a até 24 blocos de quem anda embaixo dela (seed 1); os traçados e os brilhos usam a cota dos halos de longe. Medido de novo com as árvores, no jogo: no máximo +0,08 ms com o limite cheio (critério 8) |
| Mods que trocam a geração do Overworld | Floresta ausente ou cortada | O mixin age por último; testar com um deles antes de publicar |
| Shader packs | Halos somem | Documentar como não suportado nesta etapa |
| Rio ou vila na borda da floresta | Água ou casas cortadas | Resolvido no bloco B: margem na borda e vilas impedidas |
| Mundo já existente | A floresta só surge em áreas novas | Documentar; testar sempre em mundo novo |

# Plano da etapa 2: a floresta viva

A etapa 2 do [ESBOCO.md](ESBOCO.md): mais plantas, borboletas, outros bichos e sons. Está dividida em
blocos de execução, cada um com modelo e nível de raciocínio, aprovados com o autor em 2026-12-20. **Os blocos A e B
estão concluídos** ([decisões do A](#decisões-do-bloco-a), [do B](#decisões-do-bloco-b)); o B deixou um
[adendo aberto](#adendo-a-forma-do-cogumelo-gigante), a forma do cogumelo gigante. O próximo é o D:
não há bloco C, porque o que ele faria saiu do projeto, e as letras dos outros não mudaram.

**Objetivo:** entrar na floresta e vê-la viva: luzes que se movem na névoa e que de longe podem ser bicho, borboleta ou
cogumelo, plantas novas no chão e sons próprios. Sem fantasma, baú nem fuga.

## Premissas

As quatro da etapa 1 (P1 a P4) continuam valendo.

| # | Premissa | Se mudar |
| :--- | :--- | :--- |
| P5 | Todo mob passa por uma parada antes de existir: o autor traz as referências e aprova modelo e textura. Nenhum é variação de um mob do jogo | Contraria a VISAO |
| P6 | A borboleta vem primeiro. Os outros bichos vêm depois, um de cada vez, decididos ao começar o bloco F | Mudam a ordem e o conteúdo dos blocos E e F |
| P7 | Toda luz nova (planta, borboleta, bicho) tem a camada de brilho recolorível, como os blocos da etapa 1 | A fase vermelha da etapa 5 teria de refazer cada uma |

## O que entra e o que fica fora

**Entra:** plantas novas, borboletas, outros bichos (uma fauna um pouco maior, pedida pelo autor) e sons.
O que entra de plantas e borboletas foi decidido no bloco A; os outros bichos são decididos no F e os sons, no G.

**Fica fora:** o fantasma e o grunhido (etapa 3), câmara e baú (etapa 4), a fase vermelha, os cogumelos que lançam e o
voo das borboletas rumo à saída (etapa 5). A etapa 2 só deixa pronto o que a 5 vai usar: cor recolorível e um ponto de
controle no voo da borboleta.

## O que a etapa exige

- **Luz que se move.** Os brilhos da copa (`Glints`) já se movem e levam halo; as borboletas partem deles. O
  novo é a quantidade, dentro da névoa da floresta, sem passar de 1 ms por quadro (critério 8 da etapa 1).
- **O servidor segue de dia.** A noite da floresta é só visual (P1). Os bichos não podem depender da hora nem da
  luz do servidor para aparecer, ou somem ao meio-dia.
- **Primeira entidade do mod.** Hoje só há os mobs do jogo, nas cavernas. O que a borboleta definir (brilho
  na entidade, troca de cor, animação, nascimento) os outros bichos e o fantasma da etapa 3 reaproveitam.
- **Modelo 3D pelo kit.** O kit já confere `.bbmodel` de entidade (regras M03 a M06). Falta no `arte.toml` um perfil de
  textura de entidade e o contrato de ossos de cada bicho. A animação usa a do próprio jogo, por quadros-chave, como a
  do Warden e a do sapo, sem biblioteca de animação, como decidido na tarefa 1 da etapa 1.
- **Sons fora do kit.** O kit não tem regra para áudio, e hoje o bioma só usa o som de caverna do jogo como som de
  clima. Origem e processo são decididos no bloco G: provavelmente sons do jogo e também sons novos.
- **Textura com pesquisa.** Toda textura nova segue o ciclo do kit, com 5 a 6 fontes reais antes de desenhar (regra 11
  de [arte/DIRECAO.md](../arte/DIRECAO.md)).

## Decisões do bloco A

Fechadas com o autor em 2026-12-20 e registradas também na [VISAO](VISAO.md#decisões-da-etapa-2).

| Tema | Decisão | Bloco |
| :--- | :--- | :--- |
| Plantas | Quatro, dos conceitos 2 e 3: flor-bulbo ciano (brilha; floresta e vale), tufo de flores brancas (brilho fraco; floresta), flor roxa baixa (não brilha; floresta e vale) e folhagem azul crespa (não brilha; floresta) | B |
| Poças | No vale: água rasa com fundo que brilha e flor flutuante brilhante no centro. Dois blocos novos. **Mudou no bloco B:** o fundo é a terra do vale, e a flor é rara | B |
| Cogumelos gigantes | Seis, fechados, um na ponta de cada raiz principal, no pé do paredão. De 5 a 7 blocos. Não brilham; a etapa 5 os abre e acrescenta brilho e lançamento | B |
| Mobs do jogo | Nenhum nasce na superfície, em nenhuma zona. **Mudou no bloco B:** nas cavernas nascem normalmente | E, F |
| Borboleta | Poucas na floresta e várias em volta da coroa da árvore central | D, E |
| Referências da borboleta | O autor traz no começo do bloco D, que não começa sem elas | D |

Tudo que brilha entre as novidades (flor-bulbo, flores brancas, flor da poça, borboleta) segue a P7.

## Blocos

| Bloco | Conteúdo | Pronto quando | Modelo | Parada |
| :--- | :--- | :--- | :--- | :--- |
| A | **Decisões e referências.** Fechar com o autor o que os blocos seguintes precisam: referências da borboleta, quais plantas, poças brilhantes no vale, se os cogumelos gigantes já aparecem fechados como enfeite, se mobs do jogo nascem no bioma. Sons ficam para G e os outros bichos para F. Sem código | Decisões registradas na VISAO e aqui | Opus 5.5 High | O autor decide |
| B | **Plantas e arte nova.** As quatro plantas, as poças (água sobre a terra e a flor rara), os seis cogumelos gigantes fechados na ponta das raízes, como decidido em A. Pelo kit, com pesquisa, e na geração das zonas. Também vasos, tesoura, cristais baixos, solo azul com toque suave, lápis-lazúli, azaleias e a névoa embaixo da terra ([decisões](#decisões-do-bloco-b)) | O autor aprova cada textura e confere no jogo | Opus 5.5 High | Aprovar texturas; conferir no jogo |
| D | **Arte da borboleta.** Pesquisa, referências do autor, modelo `.bbmodel`, textura base e camada de brilho, perfil de entidade e contrato de ossos no kit | O autor aprova modelo e textura | Opus 5.5 High | Aprovar modelo e textura antes de qualquer código |
| E | **A borboleta no jogo.** Entidade, voo entre copas e cogumelos, bater de asas, brilho e halo recoloríveis. Poucas na floresta e várias em volta da coroa da árvore central, a qualquer hora, com limite por jogador. Um ponto de controle no voo para a etapa 5, sem o comportamento | Comparação com o conceito 2; `halometer` com os halos em movimento dá no máximo 1 ms; servidor dedicado sobe | Opus 5.5 **Extra High** | Conferir no jogo |
| F | **Outros bichos, um de cada vez.** A fauna maior: animais, insetos, mobs e monstros, decididos ao começar o bloco. Cada um repete o ciclo de D e E: referências do autor, arte aprovada, depois o jogo | O autor aprova cada bicho no jogo | Arte: Opus 5.5 High. Entidade: High se seguir os padrões da borboleta, **Extra High** se trouxer o que ela não tem (andar no chão, atacar, fugir) | Aprovar a arte de cada bicho; conferir no jogo |
| G | **Sons.** Origem e processo decididos ao começar o bloco. Som de fundo por zona, com a floresta mais cheia e o vale mais quieto, sons esporádicos, sons dos bichos e dos blocos novos, legendas | O autor ouve e aprova no jogo | Opus 5.5 High | Ouvir e aprovar |
| H | **Ajuste fino e medição.** Densidades, limites de população e os critérios abaixo | Todos os critérios | Opus 5.5 High | Critérios de aceitação |

Se um bloco em High falhar duas vezes no "Pronto quando", passar para Extra High.

### Por que esta ordem e estes níveis

- **A primeiro:** mob, planta e textura dependem das respostas do autor, e nenhum mob nasce sem parada (P5).
- **B antes de D e E:** o autor vê a arte nova antes do risco técnico.
- **D antes de E:** a arte da borboleta é aprovada antes de ela existir no jogo. D é arte e aprovação, por isso High.
- **E em Extra High:** é a primeira entidade, e a primeira luz que se move dentro da névoa, no limite de 1 ms. Um padrão errado aqui passa para todos os bichos de F e para o fantasma da
  etapa 3.
- **F depois da borboleta:** cada bicho reaproveita o que ela definiu e vem um de cada vez, decidido com o autor.
- **G perto do fim:** os sons dependem do que já existe (bichos, plantas, zonas). O vale quieto prepara o grunhido da
  etapa 3 e o silêncio da virada da etapa 5.
- **H por último:** medir e corrigir, como o bloco F da etapa 1.

## Decisões do bloco B

Fechadas com o autor em 2026-12-20 e 2026-12-21, olhando as pranchas e as capturas do jogo.

| Tema | Decisão |
| :--- | :--- |
| Texturas | Aprovadas e publicadas: flor-bulbo, tufo de flores brancas, flor roxa (paleta nova `flor`), folhagem azul e vitória-régia; chapéu e pé do cogumelo gigante (paleta nova `fungo`, simples como os blocos de cogumelo do jogo) |
| Vitória-régia | Fica a primeira versão, de nervuras em raio e flor em estrela; a segunda, de folha acolchoada e flor irregular, não agradou mais. É **rara**: só 1 poça em 10 tem a flor, e ela deve ser difícil de achar |
| Fundo das poças | **Só a terra do vale.** O lodo que brilhava, em manchas, parecia folhas caídas na água e saiu, com bloco e ficha |
| Tufo de flores brancas | **Raro e sempre sozinho**: um pé a cada 6 trechos da floresta, mais ou menos, e nunca dois a menos de 16 blocos. Pode ganhar uma utilidade no futuro |
| Vasos | Flor-bulbo, tufo branco, flor roxa, folhagem azul e cogumelo azul vão no vaso do jogo. As que brilham continuam brilhando nele, com a mesma luz e o halo |
| Tesoura | As plantas do bioma, a cortina das árvores e a vitória-régia **só soltam o item com tesoura**. Com a mão ou outra ferramenta, não soltam nada |
| Cristal azul | O contorno de cada fase é o da ametista, de 3 a 7 px de altura: o jogador sobe nele andando, sem pular |
| Madeira | Chama-se **pau-roxo** (*Purpleheart*, gênero *Peltogyne*): madeira roxa, casca cinza e raízes altas, como a nossa. Tábua, madeira, versões descascadas, escada, laje, cerca, portão, placa de pressão e botão, com receitas, drops, fogo e uso iguais aos do carvalho; o machado tira a casca. O `PurpleheartTest` compara tudo com o carvalho. Porta, alçapão, placa, placa suspensa e barco vêm depois, com desenho próprio |
| Cristal na mão | O cristal azul chama-se **celestina** (*Celestine*). A 4ª fase solta o **fragmento de celestina**, na mesma quantidade da ametista: 4 com picareta, até 16 com Fortuna III, 2 sem ela; com toque suave, o próprio bloco. O fragmento servirá para receitas futuras |
| Solo azul | Quebrado, solta a **terra azul**, como o bloco de grama do jogo. O bloco inteiro só vem com **toque suave** |
| Lápis-lazúli | Mais comum no fundo do bioma, cerca de metade a mais que fora dele. À mostra, só no alto das cachoeiras, na zona 2, e raro: um veio de 2 a 4 blocos em cerca de 1 de cada 5 cachoeiras. **Os outros minérios nascem como em qualquer floresta** |
| Azaleias | Só na **zona 1**, com a mesma chance de qualquer bioma (medido: 6 árvores em 800 trechos com caverna exuberante, contra 7 fora do bioma). A azaleia do jogo nasce de uma caverna exuberante, então essas cavernas continuam existindo embaixo da zona 1, onde o mundo já as teria. Ficam a pelo menos 8 blocos da borda |
| Embaixo da terra | Sem névoa nem esporos ([névoa](#6-névoa)) |
| Sapo | No bloco F, o sapo do jogo entra no bioma, azulado: exceção à P5, pedida pelo autor. O que ele come fica para decidir lá |
| Mobs do jogo | **Nas cavernas embaixo das três zonas, nascem como em qualquer floresta**, e nas cavernas exuberantes, como nas do jogo. **Na superfície, nenhum**, de dia ou de noite: nem phantom, patrulha, vendedor ambulante, reforço de zumbi ou cavalo-esqueleto de raio. Ovo, gaiola e comando funcionam em qualquer lugar. Um mob de fora ainda pode entrar andando. O `SurfaceSpawnsTest` confere |
| Poças na geração | Entram depois dos minérios do jogo, que trocavam o fundo da água por magma |
| Cogumelo gigante | Fica como está, fechado na ponta de cada raiz principal, até a forma ser revista ([adendo](#adendo-a-forma-do-cogumelo-gigante)). Onde a raiz termina antes do paredão, o cogumelo fica na ponta dela |

### Adendo: a forma do cogumelo gigante

Hoje é um ovo fechado de 5 a 7 blocos sobre um pé fino, na ponta de cada raiz. O autor não viu como ele abriria de
forma convincente nem como o jogador subiria nele para pular de volta à zona 2, a 24 blocos acima. Três caminhos, para
retomar depois:

1. **Estrela-da-terra** (recomendado): o fungo *Geastrum* nasce como uma bola fechada no chão e, ao abrir, a casca se
   racha em pontas que se deitam em volta, como uma flor. Fechado, é um domo baixo de uns 5×5 e 2 ou 3 de altura. Na
   fuga, abre em 3 ou 4 etapas, em uns 2 segundos, com som e esporos, e o miolo acende azul; quem pisa no miolo sai
   lançado para cima e na direção do paredão, numa nuvem de esporos. O fungo *Pilobolus*, que dispara a cápsula de
   esporos, é o parente real do lançamento.
2. **Flor azul gigante**, ideia do autor: um botão fechado de 3 ou 4 blocos que abre as pétalas no chão; o miolo vira o
   trampolim.
3. **Cogumelo-mola baixo:** chapéu largo e achatado rente ao chão, que na fuga sobe e vira uma superfície elástica,
   como um bloco de slime muito forte. Mais simples, menos convincente ao abrir.

Em todos, abrir é trocar os blocos em etapas, como o jogo faz com o que cresce.

## Critérios de aceitação

Propostos; podem ganhar itens nos blocos F e G. O bloco A ajustou o 4 e acrescentou o 8.

1. Na floresta, de 30 blocos ou mais, borboleta e cogumelo viram o mesmo brilho difuso, e só de perto dá para saber o
   que é.
2. Ligar os halos custa no máximo 1 ms por quadro, com borboletas e o limite cheio.
3. Toda luz nova fica vermelha pela `GlowColors`, e um teste faz a troca.
4. Ao meio-dia do servidor, borboletas aparecem na floresta e em volta da coroa da árvore central, e nunca fora do
   bioma.
5. O `FreedomTest` cobre os blocos novos, e gerar a floresta continua levando no máximo 25% mais tempo que gerar uma
   floresta comum.
6. O vale é mais silencioso que a floresta, e todo som tem legenda.
7. Servidor dedicado inicia sem erro, com as entidades sincronizadas.
8. Nenhum mob do jogo nasce na superfície do bioma, em nenhuma zona, e nas cavernas embaixo eles nascem normalmente.
