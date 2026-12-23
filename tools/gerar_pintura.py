#!/usr/bin/env python3
"""Gera em src/main/resources os recursos do sistema de pintura que o original montava em tempo de execução:
estênceis recortados, óculos de giz vestidos (armação e lentes na mesma textura) e modelos com variações.
Uso: gerar_pintura.py (a partir da raiz do projeto)"""
import json, pathlib, re, struct, zlib

RAIZ = pathlib.Path(__file__).resolve().parent.parent
GERADO = RAIZ / 'src/generated/resources/assets/openblocks'
SAIDA = RAIZ / 'src/main/resources/assets/openblocks'


def ler_png(p):
    d = p.read_bytes(); i = 8; idat = b''
    while i < len(d):
        n, t = struct.unpack('>I4s', d[i:i + 8]); c = d[i + 8:i + 8 + n]; i += 12 + n
        if t == b'IHDR': w, h, bits, tipo, _, _, inter = struct.unpack('>IIBBBBB', c)
        elif t == b'IDAT': idat += c
    canais = {2: 3, 6: 4}[tipo]
    assert bits == 8 and not inter
    r = zlib.decompress(idat); st = w * canais; ant = bytearray(st); saida = []
    for y in range(h):
        f = r[y * (st + 1)]; l = bytearray(r[y * (st + 1) + 1:(y + 1) * (st + 1)])
        for x in range(st):
            a = l[x - canais] if x >= canais else 0
            b = ant[x]
            c = ant[x - canais] if x >= canais else 0
            if f == 1: v = a
            elif f == 2: v = b
            elif f == 3: v = (a + b) // 2
            elif f == 4:
                q = a + b - c; pa, pb, pc = abs(q - a), abs(q - b), abs(q - c)
                v = a if pa <= pb and pa <= pc else b if pb <= pc else c
            else: v = 0
            l[x] = (l[x] + v) & 255
        ant = l
        saida.append([(tuple(l[x:x + canais]) + (255,))[:4] for x in range(0, st, canais)])
    return saida


def gravar_png(p, linhas):
    bruto = b''.join(b'\0' + bytes(c for px in l for c in px) for l in linhas)
    def bloco(t, c): return struct.pack('>I', len(c)) + t + c + struct.pack('>I', zlib.crc32(t + c))
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_bytes(b'\x89PNG\r\n\x1a\n' + bloco(b'IHDR', struct.pack('>IIBBBBB', len(linhas[0]), len(linhas), 8, 6, 0, 0, 0))
                  + bloco(b'IDAT', zlib.compress(bruto, 9)) + bloco(b'IEND', b''))


def gravar(nome, dados):
    p = SAIDA / nome
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(dados, indent=1) + '\n')


# desenhos lidos do próprio enum, para não haver duas cópias
fonte = (RAIZ / 'src/main/java/openblocks/paint/StencilPattern.java').read_text()
padroes = [(n, ''.join(re.findall(r'"([ X]{16})"', corpo))) for n, corpo in re.findall(r'^\t([A-Z0-9_]+)\((.*?)\)[,;]', fonte, re.S | re.M)]
assert len(padroes) == 15 and all(len(b) == 256 for _, b in padroes)

fundo = ler_png(GERADO / 'textures/item/stencil.png')
variacoes = []
for i, (nome, bits) in enumerate(padroes):
    nome = nome.lower()
    gravar_png(SAIDA / f'textures/item/stencil/{nome}.png', [[(0, 0, 0, 0) if bits[y * 16 + x] == 'X' else fundo[y][x] for x in range(16)] for y in range(16)])
    gravar(f'models/item/stencil/{nome}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'openblocks:item/stencil/{nome}'}})
    variacoes.append({'predicate': {'openblocks:pattern': i}, 'model': f'openblocks:item/stencil/{nome}'})
gravar('models/item/stencil.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'openblocks:item/stencil/creeper_face'}, 'overrides': variacoes})

armacao = ler_png(GERADO / 'textures/models/glasses_crayon.png')
lentes = ler_png(GERADO / 'textures/models/glasses_crayon_overlay.png')
gravar_png(SAIDA / 'textures/models/glasses_crayon_worn.png', armacao + lentes)

gravar_png(SAIDA / 'textures/block/canvas_paint.png', [[(255, 255, 255, 255)] * 16] * 16)

for nome in ('pencil', 'crayon'):
    # os overrides não são herdados do modelo pai
    gravar(f'models/item/{nome}.json', json.loads((GERADO / f'models/block/{nome}.json').read_text()))
    for forma in ('block', 'panel', 'half', 'stairs'):
        gravar(f'models/block/imaginary/{nome}_{forma}.json', {'parent': f'openblocks:block/imaginary_{forma}', 'textures': {
            'block': f'openblocks:block/{nome}_block', 'full_panel': f'openblocks:block/{nome}_panel', 'half_panel': f'openblocks:block/{nome}_half_panel'}})
gravar('models/block/imaginary.json', {'textures': {'particle': 'openblocks:block/pencil_block'}, 'elements': []})
gravar('blockstates/imaginary.json', {'variants': {'': {'model': 'openblocks:block/imaginary'}}})

gravar('models/item/glyph.json', {'parent': 'openblocks:item/glyph_base', 'textures': {'glyph': 'minecraft:font/ascii'}})
gravar('models/item/canvas_glass.json', {'parent': 'openblocks:block/canvas'})
if (GERADO / 'models/item/canvas_glass.json').exists(): (SAIDA / 'models/item/canvas_glass.json').unlink()
