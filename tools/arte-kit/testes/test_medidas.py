import unittest

from artekit import medidas
from artekit.png import Imagem

T = (0, 0, 0, 0)
P, B = (0, 0, 0, 255), (255, 255, 255, 255)


class TestMedidas(unittest.TestCase):
    def test_percentil_nearest_rank(self):
        v = list(range(1, 101))
        self.assertEqual(medidas.percentil(v, .5), 50)
        self.assertEqual(medidas.percentil(v, .95), 95)
        self.assertEqual(medidas.percentil(v, .99), 99)
        self.assertEqual(medidas.percentil(v, .0), 1)
        self.assertEqual(medidas.percentil([7], .95), 7)
        with self.assertRaises(ValueError):
            medidas.percentil([], .5)

    def test_cores_ignora_alfa_e_transparentes(self):
        img = Imagem(2, 2, [(1, 2, 3, 255), (1, 2, 3, 100), (9, 9, 9, 0), (4, 5, 6, 255)])
        self.assertEqual(medidas.cores(img), 2)
        self.assertTrue(medidas.alfa_parcial(img))
        self.assertFalse(medidas.alfa_parcial(Imagem(1, 1, [P])))

    def test_orfaos(self):
        # pixel único de cor diferente dos vizinhos é órfão; blocos de cor igual não
        img = Imagem(3, 3, [P, P, P, P, B, P, P, P, P])
        self.assertEqual(medidas.contagem_orfaos(img), 1)
        liso = Imagem(3, 3, [P] * 9)
        self.assertEqual(medidas.contagem_orfaos(liso), 0)
        sozinho = Imagem(3, 3, [T, T, T, T, P, T, T, T, T])
        self.assertEqual(medidas.contagem_orfaos(sozinho), 1)
        self.assertAlmostEqual(medidas.fracao_orfaos(img), 1 / 9)

    def test_contraste_e_ocupacao(self):
        img = Imagem(2, 2, [P, B, T, T])
        self.assertAlmostEqual(medidas.contraste(img), 255.0)
        self.assertEqual(medidas.ocupacao(img), 0.5)
        self.assertEqual(medidas.contraste(Imagem(1, 1, [T])), 0.0)
        self.assertTrue(medidas.vazia(Imagem(1, 1, [T])))

    def test_luz_diagonal(self):
        # claro em cima/esquerda, escuro embaixo/direita -> positivo
        claro_e = Imagem(3, 3, [B, B, B, B, P, P, B, P, P])
        self.assertGreater(medidas.luz_diagonal(claro_e), 0)
        escuro_e = Imagem(3, 3, [P, P, P, P, B, B, P, B, B])
        self.assertLess(medidas.luz_diagonal(escuro_e), 0)
        self.assertIsNone(medidas.luz_diagonal(Imagem(1, 1, [B])))

    def test_halo(self):
        # claro cercado de claros (degradê) contra claro solto no escuro
        C = (200, 200, 200, 255)
        degrade = Imagem(5, 5, [P] * 5 + [P, C, C, C, P] + [P, C, B, C, P] + [P, C, C, C, P] + [P] * 5)
        solto = Imagem(3, 3, [P, P, P, P, B, P, P, P, P])
        self.assertGreater(medidas.halo(degrade), 0.7)
        self.assertEqual(medidas.halo(solto), 0.0)
        self.assertIsNone(medidas.halo(Imagem(2, 1, [P, P])))          # uma luminância só
        self.assertIsNone(medidas.halo(Imagem(3, 1, [B, T, P])))       # o claro não tem vizinho opaco
        self.assertIn("halo", medidas.medir(degrade))


if __name__ == "__main__":
    unittest.main()
