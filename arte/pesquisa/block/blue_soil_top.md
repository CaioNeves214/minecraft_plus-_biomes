# Pesquisa: block/blue_soil_top

**Pedido:** atualizar a textura do solo com grama azul de acordo com as regras novas do kit, mantendo "os blocos azuis
mesmo, com as gramas azuis".

**Parente real:** gramíneas e musgos glaucos, que são azuis de verdade: a festuca-azul, em touceiras finas, e o musgo
almofada, em tufos cinza-azulados no chão da mata.

## Fontes

1. [Festuca glauca, RHS](https://rhs.org.uk/plants/7181/festuca-glauca-vill/details): touceira perene de folhas finas
   azul-acinzentadas, mais verde no inverno.
2. [Festuca glauca, NC State Extension](https://plants.ces.ncsu.edu/plants/festuca-glauca/common-name/blue-fescue/):
   folhagem glauca, de textura fina, em touceiras compactas.
3. [Blue fescue, Wisconsin Extension](https://hort.extension.wisc.edu/articles/blue-fescue-festuca-ovina-glauca/): as
   folhas saem do centro e se abrem para fora, formando um monte denso; o azul é mais forte ao sol.
4. [Leucobryum glaucum (Wikipedia)](https://EN.wikipedia.com/wiki/Leucobryum_glaucum): musgo em almofadas, da Europa e
   da América do Norte.
5. [Pincushion mosses, Missouri Department of Conservation](https://mdc.mo.gov/discover-nature/field-guide/pincushion-mosses-leucobryum-mosses):
   montes grossos e densos, verde-esbranquiçados a azulados, no chão e em pedras da mata.
6. [Pincushion moss, Maryland Biodiversity Project](https://marylandbiodiversity.com/species/10874): montes cinza-verdes;
   a cor muda com a umidade.

## O que vira textura

| Aspecto | O que o real mostra | Como fica em 16 px |
| :--- | :--- | :--- |
| Forma e estrutura | Touceiras densas, as folhas abrem do centro para fora | Tufos de 3 a 5 px, apertados uns contra os outros |
| Material e superfície | Folhas finas, foscas, cobertas de cera | Sem brilho pontual; o claro é a ponta do tufo |
| Luz | O alto da touceira pega luz, o pé fica na sombra das folhas | Centro do tufo claro, borda e chão entre tufos escuros, sem ponto claro encostado no escuro |
| Cor e variação | Azul-acinzentado, mais claro nas pontas | A rampa `grama`, sem tom quase preto e com passos iguais; nenhum escuro isolado, nenhum salto de mais de um tom e meio entre vizinhos |
| Movimento e partículas | Balança com o vento | — (o jogo não anima o topo) |

## Como entra no mod

- **Visão do mod:** o chão azul do bioma; o valor médio fica perto da textura aprovada, para o vale não escurecer.
- **Minecraft:** âncoras `grass_block_top`, `moss_block` e `warped_nylium`: superfície salpicada, sem desenho que repita.
  Regras 12, 13 (grama em tufos curtos, ponta clara e pé escuro) e 18 (mosaico sem repetição).
- **Revisão do autor, depois de ver no jogo:** pontos muito escuros e soltos; ele pediu um azul mais claro, com a
  passagem de um pixel para o outro mais gradual, mantendo os tufos.
- **O que ficou de fora do real:** a mudança de cor com a estação.
