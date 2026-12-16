# Pesquisa: block/forest_log_top

**Pedido:** refazer o topo do tronco com as regras novas. A madeira é lavanda (#816B92), e as tábuas futuras saem
dessa cor.

**Parente real:** o corte de um tronco, com a madeira roxa do *Peltogyne* (purpleheart).

**Terceira versão, a pedido do autor:** os anéis seguem à risca o topo dos troncos do jogo. Medido anel por anel no
carvalho, de fora para dentro: casca, faixa clara, quadrado escuro de 12 px, faixa clara larga de dois anéis, quadrado
escuro de 6 px, faixa clara e miolo escuro de 2×2. A primeira versão tinha anéis irregulares, rachadura e medula fora do
centro; a segunda, um quadrado a mais.

## Fontes

1. [Wood structure and function (Forest Products Laboratory)](https://webarchive.library.unt.edu/eot2008/20081204200315/http:/www.fpl.fs.fed.us/documnts/fplgtr/fplgtr113/ch02.pdf):
   de fora para dentro: casca externa, casca interna, câmbio, alburno, cerne e medula.
2. [Cross-section of a pine log (Te Ara)](https://teara.govt.nz/en/diagram/16849/cross-section-of-a-pine-log): o corte
   com os anéis, o alburno claro por fora e o cerne escuro por dentro.
3. [Tree trunk rings and black lines (Woodland Trust)](https://www.woodlandtrust.org.uk/blog/2021/12/tree-trunk-rings-black-lines/):
   cada ano, um lenho claro de primavera e um escuro de verão; linhas escuras marcam anos difíceis.
4. [Wood growth and structure (University of Arizona Extension)](https://extension.arizona.edu/sites/extension.arizona.edu/files/attachment/WoodGrowthStructure.pdf):
   o cerne escurece com óleos, resinas e taninos; o alburno conduz a seiva.
5. [Purpleheart (CIRAD Tropix)](https://tropix.cirad.fr/FichiersComplementaires/EN/America/PURPLEHEART%202024.pdf):
   alburno de 5 a 10 cm, nitidamente separado do cerne.
6. [Species Specs: Purpleheart (Hardwood Floors)](https://hardwoodfloorsmag.com/2021/04/30/species-specs-purpleheart/):
   cerne marrom ao corte que fica roxo-berinjela ao ar, e escurece com a luz.

## O que vira textura

| Aspecto | O que o real mostra | Como fica em 16 px |
| :--- | :--- | :--- |
| Forma e estrutura | Casca, alburno, cerne com anéis, medula; rachaduras radiais que nascem na casca ao secar | Borda de 1 px de casca e os três quadrados do jogo: o externo, o intermediário e o miolo de 2×2 no centro, com faixas claras entre eles |
| Material e superfície | Madeira serrada, fosca, com veios | Quadrados contínuos, com um ou dois pixels de um tom vizinho; as faixas claras quebradas a cada 3 a 5 px |
| Luz | O topo pega luz por igual | Luz neutra; a borda de cima da casca um pouco mais clara que a de baixo |
| Cor e variação | Alburno claro e acinzentado, cerne roxo | Rampa `cerne` em volta de #816B92 para o miolo |
| Movimento e partículas | Nenhum | Nenhum |

## Como entra no mod

- **Visão do mod:** a madeira lavanda do bioma; o cerne já tem a cor das tábuas, que serão feitas depois.
- **Minecraft:** âncoras `oak_log_top`, `cherry_log_top` e `dark_oak_log_top`. Medido no jogo: o miolo do topo e a
  tábua usam os mesmos tons em todas as madeiras (a tábua só ganha um tom escuro para as frestas). A cerejeira é o caso
  mais próximo: casca escura, miolo e tábua claros.
- **O que ficou de fora do real:** a rachadura, a medula fora do centro e o anel de alburno, que quebrariam os três
  quadrados do jogo; a mudança do roxo com o tempo e os raios medulares, finos demais para 16 px.
