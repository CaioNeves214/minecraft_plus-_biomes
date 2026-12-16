# Pesquisa: block/forest_leaves_glow

**Pedido:** deixar a árvore central mais brilhante e chamativa vista da borda do vale, "com traçados de luz que se
desenham na copa em roxo e azul", para chegar perto dos conceitos.

**Parente real:** o micélio luminoso, o *foxfire*. Fungos como *Mycena*, *Armillaria* e *Panellus* soltam luz pelos
próprios fios (hifas), que se espalham em rede sobre folhas caídas e madeira em decomposição. Na árvore central, a camada
de brilho desenha esses fios sobre as folhas: um fungo que vive na copa e a ilumina por fora.

## Fontes

1. [Foxfire (Wikipedia)](https://en.wikipedia.org/wiki/Foxfire): o brilho de fungos em madeira em decomposição; cita
   *Panellus stipticus* e *Omphalotus* entre as espécies. O nome viria de "fogo falso".
2. [Light in the forest (Northern Woodlands)](https://northernwoodlands.org/knots_and_bolts/light-in-forest): em várias
   espécies a luz sai do micélio, o feixe de fios finos (hifas) que forma o corpo do fungo e entra na madeira e no solo.
3. [Heinzelmann et al., *Mycena crocata* (Mycoscience, 2024)](https://www.jstage.jst.go.jp/article/mycosci/65/4/65_MYC633/_html/-char/en):
   espécie comum em folhas caídas de faia, que só agora se viu luminosa; na maioria das *Mycena* só o micélio brilha.
4. [Bioluminescence patterns among North American *Armillaria* (Fungal Biology, 2015)](https://ui.adsabs.harvard.edu/abs/2015FunB..119..528M):
   o micélio e os cordões (rizomorfos) brilham com pico entre 515 e 525 nm, um verde-azulado contínuo, só em células vivas.
5. [*Panellus stipticus* (MushroomExpert)](https://mushroomexpert.com/fungionwood/gilled%20fungi/species%20pages/Panellus%20stipticus.htm):
   a luz se concentra nas bordas das lamelas e nas junções; brilho fraco, que a foto só pega com exposição longa.
6. [Mycelium (Australian National Botanic Gardens)](https://anbg.gov.au/fungi/mycelium.html): as hifas crescem pela
   ponta e se ramificam um pouco atrás dela, num leque com ligações entre os fios; juntas formam cordões visíveis.

## O que vira textura

| Aspecto | O que o real mostra | Como fica em 16 px |
| :--- | :--- | :--- |
| Forma e estrutura | Fios finos que se ramificam atrás da ponta, em leque, com ligações entre eles; cordões mais grossos onde se juntam | Dois ou três fios de 1 px que entram por uma borda, se ramificam e se ligam, nunca retos por mais de 2 a 3 px; um nó de 2×2 onde os fios se cruzam |
| Material e superfície | Fios sobre a folha, seguindo as nervuras e as bordas | Os fios passam por cima das folhas da textura base, junto aos talos, e nunca sobre os buracos |
| Luz | Contínua e fraca no fio; mais forte nos nós e nas pontas que crescem | Tom mais claro só nos nós e nas pontas, com os tons médios em volta (regra 12); o corpo do fio no tom médio |
| Cor e variação | Verde-azulado no real | A camada é neutra (rampa `luz`) e o jogo tinge: azul nas folhas azuis e roxo nas roxas, como pedem os conceitos e a fuga, que a deixa vermelha |
| Movimento e partículas | Brilho parado | Sem animação; os brilhos que sobem da copa são partículas à parte |

## Como entra no mod

- **Visão do mod:** mistério e magia (regra 17): base escura das folhas com acentos luminosos que puxam o olhar; da borda
  do vale, os fios acendem a copa em azul e roxo, e o jogador quer ir até ela.
- **Minecraft:** âncoras `glow_lichen` (fios e manchas que brilham sobre um bloco), `cave_vines_lit` (luz em pontos ao
  longo de um fio) e `oak_leaves` (a grade das folhas por baixo); regras 12, 15 e 19.
- **Ficou de fora:** a cor verde do real, porque o bioma é azul e roxo; a espessura real dos fios, que em 16 px some, e
  por isso eles têm 1 px e nós de 2×2.
