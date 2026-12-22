# Pesquisa: block/giant_mushroom_cap

**Pedido:** cogumelos gigantes fechados no pé do paredão, de 5 a 7 blocos, que não brilham; na etapa 5 abrem e lançam
o jogador (bloco A da etapa 2). Esta nota cobre o chapéu e o pé (`giant_mushroom_stem`).

**Parente real:** o cogumelo-parasol (*Macrolepiota procera*) na fase de "baqueta", com o chapéu fechado em ovo sobre
um pé alto, que depois se abre em guarda-chuva; e o *Coprinus comatus*, cujo chapéu cilíndrico cobre quase todo o pé.

## Fontes

1. [Macrolepiota procera (Wikipedia)](https://en.wikipedia.org/wiki/Macrolepiota_procera): jovem, quase redondo ou em
   bulbo; depois abre e fica chato como um guarda-chuva.
2. [Macrolepiota procera (Naturalis)](https://mushrooms.linnaeus.naturalis.nl/linnaeus_ng/app/views/species/taxon.php?id=100091):
   chapéu globoso, como uma baqueta, e depois plano com o centro elevado; superfície com escamas.
3. [Parasol (Missouri Department of Conservation)](https://mdc.mo.gov/discover-nature/field-guide/parasol): pé alto e
   fino, de base em bulbo, com faixas como pele de cobra e um anel que corre.
4. [Parasol mushroom (Totally Wild UK)](https://totallywilduk.co.uk/2021/12/14/parasol-mushroom-macrolepiota-procera-identification/):
   começa como uma baqueta; o chapéu em ovo abre até 30 cm.
5. [Coprinus comatus (Wikipedia)](https://www.wikipedia.com/wiki/Shaggy_ink_cap): chapéu quase cilíndrico que cobre a
   maior parte do pé no começo; escamas chatas e desgrenhadas.
6. [Shaggy mane (UBC Beaty Museum)](https://explore.beatymuseum.ubc.ca/mushroomsup/C_comatus.html): o jovem é alongado,
   em forma de ovo.

Segunda rodada, depois que o autor achou o chapéu cheio de textura demais ("parece ter bolhas"): cogumelos azuis de
verdade, de chapéu liso.

7. [Lactarius indigo (Wikipedia)](https://en.wikipedia.org/wiki/Lactarius_indigo): chapéu azul-índigo, que desbota para
   azul-acinzentado; muitas vezes com zonas concêntricas, umas mais pálidas que outras.
8. [Lactarius indigo (MushroomExpert)](https://www.mushroomexpert.com/lactarius_indigo): chapéu liso; as zonas nem
   sempre aparecem; o pé tem marcas redondas irregulares.
9. [Indigo Milky (Missouri Department of Conservation)](https://mdc.mo.gov/discover-nature/field-guide/indigo-milky):
   superfície lisa e seca, manchas azul-escuras perto da borda.
10. [Entoloma hochstetteri (Wikipedia)](https://en.wikipedia.org/wiki/Entoloma_hochstetteri): chapéu azul-índigo com
    fibras finas assentadas, cor por pigmento.

## O que vira textura

| Aspecto | O que o real mostra | Como fica em 16 px |
| :--- | :--- | :--- |
| Forma e estrutura | Chapéu em ovo fechado sobre o pé; abre mais tarde | A forma fica nos blocos da estrutura; a textura é a pele |
| Material e superfície | Pele lisa e seca, com zonas mais pálidas | Quatro tons de azul muito próximos, misturados como no bloco de cogumelo do jogo; quatro manchas pálidas pequenas e irregulares |
| Luz | Fosca, quase sem brilho | Sem luz e sombra próprias: o jogo já escurece as faces |
| Cor e variação | Azul-índigo a azul-acinzentado | Azul-escuro do bioma, no meio da escala (regra 20) |
| Pé | Pé claro, liso, com marcas | Quatro tons próximos de cinza-lavanda e duas faixas mais escuras de borda irregular, na estrutura do `mushroom_stem` |

## Como entra no mod

- **Visão do mod:** mistério; fechados, parecem enfeite. O chapéu não pode brilhar agora, para a abertura da etapa 5
  ser uma surpresa.
- **Minecraft:** âncoras `red_mushroom_block` (4 tons próximos e poucas pintas redondas), `brown_mushroom_block` (4
  tons quase iguais, sem desenho) e `mushroom_stem` (tons próximos em faixas largas). A paleta `fungo` é nova e precisa
  de aprovação.
- **Ficou de fora:** as escamas do parasol, que em 16 px viravam bolhas; o anel do pé e o bulbo da base ficam para a
  forma do cogumelo, na geração.
