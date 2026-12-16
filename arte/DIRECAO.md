# Direção de arte

**Normativa.** Quem produz textura ou modelo (pessoa ou agente) segue estas regras. O usuário aprova este arquivo
(`arte.py aprovar direcao`); mudou uma letra, a aprovação cai e o `verificar` bloqueia (C03).

Cada regra cita os IDs que a verificam. "Só prancha" = nenhum script mede; confira na prancha (`arte.py prancha`).

1. **16 px por bloco; 1 texel = 1 pixel de modelo; nunca misturar densidades.** Verifica: P01, M05.
2. **Cor só das rampas da família.** Faltou cor: **pare e proponha a rampa ao usuário**; não invente. Verifica: P02, R01, R02.
3. **Item e GUI: luz do canto superior esquerdo. Entidade: topo e frente mais claros; sombra suave** (o jogo já escurece as faces). Verifica: P09 (só avisa; no vanilla a luz varia muito).
4. **Comece pela silhueta, depois tom médio, uma sombra, uma luz.** Legível em 16×16 sobre fundo claro e escuro. Verifica: P08, P12; legibilidade, só prancha.
5. **Sem suavização, desfoque, gradiente, ruído aleatório, sombreamento em travesseiro ou banding.** Dithering só em textura de material. Verifica: P03, P07, P10.
6. **Contorno: tom escuro da própria rampa, não preto puro, exceto em GUI.** Só prancha.
7. **Bioma novo muda as rampas, não a técnica; reaproveite a grade por `[[variante]]`.** Verifica: R03, P12, P13.
8. **Modelo: plano com transparência antes de muitos cubos; rotação só com motivo.** Verifica: M01, M02, M06, M07.
9. **Âncoras vanilla são referência de técnica. Copiar a textura vanilla é proibido.** Só prancha (a ficha lista as âncoras).
10. **Pedido ambíguo ou fora destas regras: pergunte, não improvise.** Só prancha.

## Acabamento, luz e sensação

Uma textura que passa no `verificar` ainda pode sair chapada. Estas regras dão o acabamento do jogo.

11. **Antes de desenhar: pesquise o objeto real, depois estude as âncoras.** A pesquisa diz como a coisa é de
    verdade; as âncoras dizem como o Minecraft a desenharia. Uma sem a outra sai chapada ou fora do jogo.

    - **Pesquise de 5 a 6 fontes** quando o pedido descreve algo que existe na vida real, ou que tem um parente real
      (um fungo que brilha, uma rocha, um líquido, uma planta, um bicho). Sirvem enciclopédia, artigo científico, guia
      de campo e foto. Procure o que vira pixel:
      - forma e estrutura: como cresce, se forma ou se monta;
      - material e superfície: liso, poroso, translúcido, úmido, áspero;
      - luz: de onde vem, onde reflete, se emite, como se espalha e onde não chega;
      - cor e variação: os tons reais, onde clareia e onde escurece;
      - movimento e partículas, quando houver.

      Peça feita de várias partes pesquisa cada parte.
    - **Sem parente real, pergunte.** Se o pedido for fantasioso demais para ter referência, pare e peça ao usuário em
      que se basear. Ofereça opções concretas do mundo real para pesquisar (um fungo, uma planta, um mineral, um
      material, um animal) e diga o que cada uma traria para a textura.
    - **Anote.** As fontes e o que cada uma muda na textura ficam em `arte/pesquisa/<categoria>/<nome>.md`, no mesmo
      caminho da ficha (modelo em `modelos/pesquisa.md` do kit). A nota acompanha a peça na aprovação.
    - **Estude as âncoras.** Em 2 ou 3 texturas vanilla do mesmo material, conte os tons, a fração de pixels
      transparentes, o tamanho da forma no quadro e o lado da luz. O desenho novo fica nessa faixa.
    - **Ao desenhar, quem manda é o mod e o jogo, não a foto.** A pesquisa informa; decidem, nesta ordem, a visão do
      mod (direção, paletas, sensação do lugar), a identidade do Minecraft (as âncoras e a técnica destas regras) e só
      então o realismo. O real é resumido em 16 px, não copiado.

    Só prancha; a nota de pesquisa é conferida na aprovação.
12. **Luz e sombra: a luz vem de um lado só e se espalha aos poucos, nunca liga e desliga.** Vale para todo
    material. O brilho de cristal, metal, água, olho de mob e peça luminosa é só o caso mais forte.

    - **Direção.** Em bloco e planta, a luz vem de cima; em item e GUI, do canto superior esquerdo (regra 3). O alto e o
      lado voltado para a luz clareiam; o pé e o lado oposto escurecem.
    - **Onde a luz pega.** Nas bordas voltadas para a luz (o contorno de cima acende), nas pontas e saliências e na
      aresta entre duas faces. As laterais do corpo, longe da luz, ficam escuras.
    - **Onde a luz não chega.** Na raiz, nas frestas, na parte de baixo e onde a peça encosta no chão ou em outra.
      É a parte mais escura, e escurece aos poucos de cima para baixo.
    - **Degradê.** Do ponto mais claro para fora, os tons descem pela escada de tons da peça (todos os tons dela, do
      escuro ao claro) um degrau por vez: o mais claro, os claros em volta, os médios e só então os escuros. Em volta dos
      dois tons mais claros, o vizinho de lado desce no máximo 3 degraus, e o da diagonal, 4. Só a divisa entre duas
      peças sobrepostas, uma na frente da outra, pode saltar.
    - **O mais claro não é branco.** É um tom quase branco da cor do material, de 1 a 3 px no centro do brilho. Branco
      puro só onde o vanilla também usa.
    - **Brilho interno** (reflexo, gota, faísca): centro claro com um halo dos tons claros; nunca um pixel claro solto no
      escuro.
    - **Proporção.** A luz forte é minoria. Meça a fração de pixels escuros, médios e claros das âncoras e fique perto
      dela. Peça que emite luz pode ter mais claros, até cerca do dobro.
    - **Relevo.** O desnível do chão vem de manchas menores que o bloco; mancha do tamanho do bloco marca a emenda.
    - **Tingimento só escurece.** O jogo multiplica a textura pela cor do tingimento, então peça tingida nunca fica mais
      clara que essa cor. Para um degradê até o quase branco, desenhe a luz já em cor.

    Na ordem de desenhar: marque de onde vem a luz; pinte o corpo no tom médio; escureça a raiz, as frestas e o lado
    oposto; acenda as bordas de cima, as pontas e a aresta; ponha os brilhos com o halo; confira os vizinhos de cada
    pixel claro. Verifica: P09, P10, P11, P14 (halo: a luz em volta dos pixels mais claros, ao menos o p10 do
    vanilla); os limites de degrau e a proporção, só prancha.
13. **O material dita a técnica.** Comece pela linha do material; sem linha, estude as âncoras (regra 11).

    | Material | Como desenhar |
    | :--- | :--- |
    | Terra, solo | Torrões de 2 a 4 px, claros em cima e escuros embaixo; poucos grãos de outra cor |
    | Grama, musgo | Tufos curtos com ponta clara e pé escuro, sobre chão levemente irregular |
    | Folhas | Cada folha inteira: clara junto ao talo, escura na ponta e na borda de baixo. Cerca de 30% de buracos, pequenos e espalhados |
    | Vinha, trepadeira | Caule contínuo, de cor própria; folhas com luz em cima |
    | Cogumelo, planta em cruz | Volume: luz no alto, sombra do lado oposto, borda escura; pintas e lamelas como detalhe |
    | Tronco, lado | O veio segue o eixo do tronco: faixas verticais de 2 a 8 px que mudam de tom e de largura, sulcos escuros que trocam de coluna de vez em quando, luz no alto de cada faixa clara. A casca é mais escura que o miolo |
    | Tronco, topo | Casca na borda e três quadrados escuros bem definidos, como nos troncos do jogo: um externo, um intermediário depois de uma faixa clara larga e o miolo de 2×2 no centro. O miolo tem os tons da tábua da mesma madeira |
    | Cristal, mineral | Cresce torto: pontas de tamanhos e inclinações diferentes, saindo de uma base comum. Como no cristal real, a luz reflete nas arestas e se junta na ponta: bordas de cima e pontas acesas em degradê (regra 12), corpo escuro com uma aresta clara que muda de coluna, raiz como a parte mais escura |

    Só prancha.
14. **Profundidade: o que está atrás é mais escuro, o que está na frente é mais claro.** Camadas sobrepostas (folhas,
    cristais, raízes) se separam pelo tom e por uma borda escura do lado da sombra. Só prancha.
15. **Divisa entre partes é suave, e nada corre reto por muito tempo.** Os tons separam as formas; linha escura
    contínua só onde o vanilla também usa. Uma fileira do mesmo tom quebra ou entorta a cada 2 a 4 px, como nas arestas
    da ametista.
    Exceção, o tronco: no lado o veio corre na vertical e as faixas chegam a 8 px; no topo os quadrados dos anéis são
    linhas contínuas. Verifica: P07; o resto só prancha.
16. **Passos de tom regulares.** O degrau do brilho não salta mais que os outros, e peças irmãs têm passos
    parecidos, para o sombreamento ter a mesma suavidade. Verifica: R02; o resto só prancha.
17. **A textura diz o que o lugar faz sentir.** A ficha diz em `uso` onde a peça aparece e qual sensação deve
    passar. Sem a sensação definida, pergunte (regra 10).

    | Sensação | Valor | Matiz e saturação | Forma |
    | :--- | :--- | :--- | :--- |
    | Ameaça, medo | Escuro, pouco contraste no corpo, luz rara | Fria ou dessaturada | Pontas, rachaduras, assimetria |
    | Mistério, magia | Base escura com acentos luminosos | Fria, com um acento saturado | Padrões que puxam o olhar |
    | Aconchego, segurança | Claro, contraste moderado | Quente, saturação média | Formas arredondadas e suaves |
    | Alegria, vida | Claro, brilhos frequentes | Saturada e variada | Formas abertas, ritmo |

    Só prancha.
18. **Confira a leitura no tamanho do jogo.** Na prancha, ao lado das âncoras: a peça em 1× e em 8×, o mosaico 3×3 e
    um mosaico grande visto de longe, para achar repetição. Peças com papéis diferentes, como dois cristais do mesmo
    lugar, têm silhuetas que se distinguem de longe. Textura de chão que aceita girar (grama, terra) pode girar ao
    acaso no blockstate, como no vanilla. Só prancha.

## Fluxo

pesquisa e âncoras (regra 11) → ficha → `compilar` → corrigir bloqueios → `prancha` → comparação com as âncoras →
aprovação do usuário → `promover`.
O usuário aprova: paletas, a primeira peça de cada família e qualquer mudança nesta direção.

## Neste mod: floresta azul e bioluminescente

Vale junto com as regras acima. As cores de partida são as medidas nos conceitos ([VISAO.md](../docs/VISAO.md)).
Sensação (regra 17): na exploração, mistério e magia, com base escura e acentos luminosos; na fuga, ameaça.

19. **Todo bloco luminoso tem duas texturas: a base, que não brilha, e a camada de brilho.** A camada de brilho usa só
    a rampa neutra da família `brilho` e o jogo a tinge com a cor do bloco. Assim o azul vira vermelho na fuga sem
    textura nova. Como os blocos luminosos do jogo (glowstone, ametista, fungos), a camada tem volume e material:
    os quatro tons da rampa dão luz de cima, sombra embaixo, pintas, arestas e facetas. A exceção é a peça que precisa
    de degradê até o quase branco, como o cristal, a cortina e o cogumelo: o tingimento só escurece, então ali o brilho é desenhado em cor, numa
    rampa própria, e a versão vermelha da fuga é uma `[[variante]]` da mesma grade.
    Verifica: P02 (a camada só tem cores de `brilho`); o tingimento, só no jogo.
20. **O que não brilha fica escuro**: os tons claros das rampas sem brilho não passam do meio da escala, para a luz
    própria se destacar à noite e na névoa. Só prancha e jogo.
21. **Folhas azuis e roxas são a mesma grade**, trocando a rampa por `[[variante]]` (regra 7). Verifica: P12.
22. **Dois cristais convivem no chão**: o azul do mod, que brilha, esguio e torto, com pontas e bordas acesas em degradê e raiz escura, em quatro fases; e
    a ametista do jogo, que não brilha. O azul não imita a silhueta baixa e larga da ametista (regra 18). Só prancha.
