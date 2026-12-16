# Pesquisa: block/forest_leaves

**Pedido:** refazer as folhas das árvores com as regras novas de luz, sombra, material e pesquisa, respeitando o
Minecraft e a direção do bioma.

**Parente real:** a copa de uma árvore de folhas largas: folhas inteiras, sobrepostas em camadas, as de fora no sol e
as de dentro na sombra das outras.

## Fontes

1. [Leaves (Lumen Learning, Biology)](https://courses.lumenlearning.com/suny-mcc-biology/chapter/leaves/): pecíolo,
   nervura central e nervuras laterais; a folha fina para a luz atravessar.
2. [Leaf (Wikipedia)](https://en.wikipedia.org/wiki/Leaf): face de cima e de baixo diferentes em cor, cera e pelos.
3. [Leaf anatomy (EBSCO Research Starters)](https://www.ebsco.com/research-starters/anatomy-and-physiology/leaf-anatomy):
   o parênquima em paliçada em cima e o esponjoso embaixo, por isso a face de cima é mais escura e brilhante.
4. [Sun and shade leaves (Cary Institute)](https://www.caryinstitute.org/sites/default/files/public/downloads/lesson-plans/growth_strategies_sun_shade_reading.docx):
   folhas de sombra, maiores e mais finas, de verde mais escuro.
5. [Self-shading in tree crowns (PMC)](https://pmc.ncbi.nlm.nih.gov/articles/PMC4246798): parte da copa sempre fica na
   sombra de outras partes, e a luz que chega ao miolo é menor e diferente.
6. [How to paint 2D foliage that leaps off the screen (Creative Bloq)](https://www.creativebloq.com/advice/how-to-paint-2d-foliage-that-leaps-off-the-screen):
   pintar a folhagem por massas, com a luz numa direção e o miolo escuro.

## O que vira textura

| Aspecto | O que o real mostra | Como fica em 16 px |
| :--- | :--- | :--- |
| Forma e estrutura | Folhas inteiras, presas pelo talo, sobrepostas | Folhas de 5 a 6 px de comprido e 2 a 3 de largura, penduradas em ângulos diferentes |
| Material e superfície | Lâmina fina, face de cima mais escura e lisa | Cinco tons no total, sem ponto de brilho |
| Luz | Mais luz junto ao talo, que fica em cima; a ponta e a borda de baixo na sombra; as folhas de dentro mais escuras | Cada folha clara no talo, escura na ponta e na borda de baixo; as de trás um tom abaixo das da frente (regra 14) |
| Cor e variação | As de sol mais claras, as de sombra mais escuras | Rampas `azul` e `roxo` aprovadas, a mesma grade nas duas |
| Movimento e partículas | Folhas que balançam | Sem animação, como as folhas do jogo |

## Como entra no mod

- **Visão do mod:** mistério e magia: base escura, luz rara (só 8% no tom mais claro). Os fios de luz da árvore
  central correm sobre as folhas e nunca sobre os buracos; folhas e fios foram deslocados juntos no bloco, para a luz
  ficar por igual nas duas diagonais.
- **Minecraft:** âncoras `oak_leaves` (33% de buracos, pequenos e espalhados), `azalea_leaves` e `cherry_leaves`.
  Os buracos ficam nas frestas entre folhas, na folha de trás, e nenhum passa de 4 px juntos.
- **O que ficou de fora do real:** as nervuras e a diferença entre as faces, pequenas demais para 16 px.
