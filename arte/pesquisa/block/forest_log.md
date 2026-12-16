# Pesquisa: block/forest_log

**Pedido:** refazer o tronco com as regras novas de luz, sombra, material e pesquisa. A madeira é lavanda, a cor da
imagem "48 Lavanda" (#816B92); o tronco é uma lavanda mais cinzenta e mais escura, e as tábuas, que virão depois,
saem lavanda-claras.

**Parente real:** a casca de veio vertical do carvalho e do abeto, com a cor puxada para o lavanda; a madeira roxa de
verdade é o *Peltogyne* (purpleheart), de cerne roxo e alburno acinzentado.

**Segunda versão, a pedido do autor:** a primeira, de cristas que se cruzam, não tinha orientação. O tronco do jogo
tem: no carvalho, 59% dos vizinhos de cima e de baixo têm o mesmo tom, contra 12% dos de lado, com faixas de até 11 px.
O autor pediu o veio vertical, afrouxando a regra 15 no tronco, e a casca um pouco mais escura.

## Fontes

1. [The language of bark (American Forests)](https://americanforests.org/article/the-language-of-bark): os tipos de
   casca; nas camadas bem presas, cristas que se cruzam, quebradas na horizontal ou contínuas, com sulcos fundos entre
   elas.
2. [Bark: from abstract art to aspirin (Arnoldia, Harvard)](https://arboretum.harvard.edu/arnoldia-stories/bark-from-abstract-art-to-aspirin/):
   a textura depende de onde se formam os câmbios de cortiça; lenticelas como riscos horizontais em algumas espécies.
3. [Periderm, rhytidome and the nature of bark (Cambridge)](https://www.cambridge.org/core/books/an-introduction-to-plant-structure-and-development/periderm-rhytidome-and-the-nature-of-bark/9E34A03743FC86D8C9B73BDF45E8B927):
   o ritidoma, camadas mortas empilhadas; câmbios mais fundos dão casca mais áspera.
4. [Bark (Wikipedia)](https://en.wikipedia.org/wiki/Bark_(botany)): casca externa e interna, lenticelas, a casca que
   racha à medida que o tronco engrossa.
5. [How to paint: Trees (Clip Studio Tips)](https://tips.clip-studio.com/en-us/articles/7585): o tronco como cilindro,
   com luz, meio-tom e sombra; a casca densa em frestas, clara no que pega luz e escura no que fica na sombra.
6. [Peltogyne purpurea (Wikipedia)](https://en.wikipedia.org/wiki/Peltogyne_purpurea) e
   [Purpleheart (CIRAD Tropix)](https://tropix.cirad.fr/FichiersComplementaires/EN/America/PURPLEHEART%202024.pdf):
   cerne que fica roxo ao ar, de vinho a violeta; alburno claro e acinzentado, bem marcado.

## O que vira textura

| Aspecto | O que o real mostra | Como fica em 16 px |
| :--- | :--- | :--- |
| Forma e estrutura | Cristas verticais separadas por sulcos fundos | Faixas verticais de 2 a 8 px que mudam de tom e de largura; quatro sulcos escuros que trocam de coluna de vez em quando. 64% dos vizinhos verticais iguais, contra 20% dos de lado |
| Material e superfície | Casca áspera, seca, sem brilho | Seis tons, sem brilho pontual; o mais claro só no alto das placas |
| Luz | Vem de cima: o alto de cada placa pega luz, o pé da placa e o sulco ficam na sombra | O tom mais claro no alto de cada faixa clara, descendo um degrau por vez; o pé da faixa um tom abaixo; sulcos nos dois tons mais escuros |
| Cor e variação | Casca mais escura e mais cinzenta que o cerne, como na cerejeira do jogo e no *Peltogyne* | Rampa `casca`: lavanda-acinzentada e escura, a sombra puxando para o azul e a luz para o rosado |
| Movimento e partículas | Nenhum | Nenhum |

## Como entra no mod

- **Visão do mod:** mistério e magia (regra 17): madeira fria e escura, de pouco contraste, para a luz das folhas, da
  cortina e dos cristais se destacar à noite. Regra 20: o tom mais claro da casca fica abaixo do meio da escala.
- **Minecraft:** âncoras `oak_log` e `dark_oak_log` (veio vertical, 6 tons, 21% escuros e 21% claros) e
  `cherry_log` (casca escura arroxeada com tábuas claras). Nos troncos do jogo a tábua tem a cor do miolo, nunca a da
  casca; por isso a casca é a parte escura e o cerne leva a lavanda da imagem.
- **O que ficou de fora do real:** as lenticelas em risco horizontal, que deixariam o lado parecido com o da cerejeira.
