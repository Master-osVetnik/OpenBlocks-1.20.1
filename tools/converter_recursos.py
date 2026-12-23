#!/usr/bin/env python3
"""Converte os recursos do OpenBlocks 1.12.2 (master) para o formato 1.20.1.

Uso: converter_recursos.py <OpenBlocks/src/main/resources> <OpenModsLib/src/main/resources> <destino resources>
Gera texturas, sons, modelos, blockstates simples, receitas, loot tables, tags e traduções.
Os arquivos em src/main/resources têm prioridade; este script só escreve em src/generated/resources.
"""
import json, os, re, shutil, sys, random

SRC, LIB, OUT = sys.argv[1:4]
OB = f'{SRC}/assets/openblocks'
OM = f'{LIB}/assets/openmods'
A = f'{OUT}/assets/openblocks'
D = f'{OUT}/data/openblocks'
COLORS = ['white','orange','magenta','light_blue','yellow','lime','pink','gray','light_gray','cyan','purple','blue','brown','green','red','black']

def load(p):
    s = open(p, encoding='utf-8').read()
    s = re.sub(r'(?m)^\s*//.*$', '', s)
    s = re.sub(r'(\s)(_comment)(\s*:)', r'\1"\2"\3', s)
    return json.loads(s)

def save(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, 'w', encoding='utf-8') as f:
        json.dump(o, f, ensure_ascii=False, indent=1)

# ---------------------------------------------------------------- arquivos copiados
if os.path.isdir(OUT):
    shutil.rmtree(OUT)
for src, dst in (('blocks', 'block'), ('items', 'item'), ('gui', 'gui'), ('misc', 'misc'), ('models', 'models')):
    shutil.copytree(f'{OB}/textures/{src}', f'{A}/textures/{dst}')
shutil.copytree(f'{OM}/textures/gui', f'{A}/textures/gui', dirs_exist_ok=True)
shutil.copytree(f'{OB}/sounds', f'{A}/sounds')
shutil.copy(f'{OM}/sounds/pageturn.ogg', f'{A}/sounds/pageturn.ogg')
if os.path.exists(f'{OB}/textures/models/miracle_magnet.png'): pass
sounds = load(f'{OB}/sounds.json')
sounds['pageturn'] = {'sounds': ['openblocks:pageturn']}
for v in sounds.values(): v.pop('category', None)
save(f'{A}/sounds.json', sounds)

# ---------------------------------------------------------------- modelos
def tex(t):
    if t.startswith('#'): return t
    ns, _, p = t.rpartition(':')
    ns = ns or 'minecraft'
    p = re.sub(r'^blocks/', 'block/', p); p = re.sub(r'^items/', 'item/', p)
    p = {'block/planks_oak': 'block/oak_planks', 'block/stone_slab_top': 'block/smooth_stone', 'block/stone_slab_side': 'block/smooth_stone_slab_side'}.get(p, p)
    return f'{ns}:{p}'

def conv_model(m, block):
    m = json.loads(json.dumps(m))
    m.pop('credit', None)
    if 'textures' in m: m['textures'] = {k: tex(v) for k, v in m['textures'].items()}
    if 'parent' in m:
        p = m['parent']
        if ':' not in p: m['parent'] = 'minecraft:' + p
    elif block and m.get('elements'):
        m = {'parent': 'minecraft:block/block', **m}
    for o in m.get('overrides', []):
        o['predicate'] = {(k if ':' in k else 'openblocks:' + k): v for k, v in o['predicate'].items()}
    return m

for kind in ('item', 'block'):
    for f in os.listdir(f'{OB}/models/{kind}'):
        if f.endswith('.json'):
            save(f'{A}/models/{kind}/{f}', conv_model(load(f'{OB}/models/{kind}/{f}'), kind == 'block'))
        else:
            os.makedirs(f'{A}/models/{kind}', exist_ok=True); shutil.copy(f'{OB}/models/{kind}/{f}', f'{A}/models/{kind}/{f}')
mtl = f'{A}/models/block/piggy.mtl'
s = open(mtl).read().replace('blocks/', 'block/'); open(mtl, 'w').write(s)
for f in ('cube_tinted', 'cube_all_tinted', 'cube_top_tinted'):
    m = load(f'{OM}/models/block/{f}.json')
    if 'parent' in m: m['parent'] = 'openblocks:block/cube_tinted'
    else: m = {'parent': 'minecraft:block/block', **m}
    save(f'{A}/models/block/{f}.json', m)

def model(name, parent, textures=None, **kw):
    if ':' not in parent: parent = ('minecraft:' if not parent.startswith('block/') or parent in VAN else 'openblocks:') + parent
    o = {'parent': parent}
    o.update(kw)
    if textures: o['textures'] = {k: tex(v if ':' in v or v[0] == '#' else 'openblocks:block/' + v) for k, v in textures.items()}
    save(f'{A}/models/{name}.json', o)
VAN = {'block/cube', 'block/cube_all', 'block/cube_bottom_top', 'block/cube_column', 'block/template_trapdoor_bottom', 'block/template_trapdoor_top', 'block/template_trapdoor_open'}
def patch(name, **kw):
    p = f'{A}/models/{name}.json'; m = json.load(open(p)); m.update(kw); save(p, m)

def state(name, variants): save(f'{A}/blockstates/{name}.json', {'variants': variants})
def m(name, x=0, y=0):
    r = {'model': name if ':' in name else f'openblocks:block/{name}'}
    if x: r['x'] = x
    if y: r['y'] = y % 360
    return r
FOUR = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
SIX = {'up': (0, 0), 'down': (180, 0), 'north': (90, 0), 'east': (90, 90), 'south': (90, 180), 'west': (90, 270)}
def simple(name, mod): state(name, {'': m(mod)})
def four(name, mod, off=0): state(name, {f'facing={d}': m(mod, 0, y + off) for d, y in FOUR.items()})
def six(name, mod): state(name, {f'facing={d}': m(mod, x, y) for d, (x, y) in SIX.items()})
def item(name, parent): save(f'{A}/models/item/{name}.json', {'parent': parent if ':' in parent else f'openblocks:block/{parent}'})

# cubos simples
model('block/elevator', 'openblocks:block/cube_all_tinted', {'all': 'elevator'})
model('block/elevator_rotating', 'openblocks:block/cube_top_tinted', {'side': 'elevator', 'top': 'elevator_rot'})
for c in COLORS:
    simple(f'{c}_elevator', 'elevator'); item(f'{c}_elevator', 'elevator')
    four(f'{c}_rotating_elevator', 'elevator_rotating'); item(f'{c}_rotating_elevator', 'elevator_rotating')
    state(f'{c}_flag', {**{f'facing={d}': m('flag_wall', 0, y) for d, y in FOUR.items()}, 'facing=up': m('flag_empty'), 'facing=down': m('flag_ground')})
    item(f'{c}_flag', 'flag_ground')
save(f'{A}/models/block/flag_empty.json', {'textures': {'particle': 'openblocks:block/flag'}, 'elements': []})
patch('block/flag_wall', render_type='minecraft:cutout'); patch('block/flag_ground', render_type='minecraft:cutout')
patch('block/paint_can', render_type='minecraft:cutout')
for b, t, r in (('heal', 'heal', None), ('sponge', 'sponge', None), ('scaffolding', 'scaffolding', 'cutout_mipped'), ('sky', 'sky_inactive', None), ('canvas', 'canvas', None)):
    model(f'block/{b}', 'block/cube_all', {'all': t}, **({'render_type': f'minecraft:{r}'} if r else {}))
    simple(b, b); item(b, b)
simple('sky_inverted', 'sky'); item('sky_inverted', 'sky')
simple('canvas_glass', 'canvas'); item('canvas_glass', 'canvas')

# escada-alçapão
for k in ('bottom', 'top', 'open'):
    model(f'block/ladder_{k}', f'block/template_trapdoor_{k}', {'texture': 'ladder'}, render_type='minecraft:cutout')
v = {}
for d, y in FOUR.items():
    for h in ('bottom', 'top'):
        v[f'facing={d},half={h},open=false'] = m(f'ladder_{h}')
        v[f'facing={d},half={h},open=true'] = m('ladder_open', 0, y)
state('ladder', v); item('ladder', 'ladder_bottom')

four('rope_ladder', 'rope_ladder', 180); patch('block/rope_ladder', render_type='minecraft:cutout')
for b, t in (('big_button', 'minecraft:block/stone'), ('big_button_wood', 'minecraft:block/oak_planks')):
    for k in ('active', 'inactive', 'inventory'):
        model(f'block/{b}_{k}_m', f'openblocks:block/big_button_{k}', {'all': t, 'particle': t})
    state(b, {f'facing={d},powered={p}': m(f'{b}_{"active" if p == "true" else "inactive"}_m', x, y) for d, (x, y) in SIX.items() for p in ('true', 'false')})
    item(b, f'{b}_inventory_m')
state('target', {f'facing={d},powered={p}': m('target_active' if p == 'true' else 'target_inactive', 0, y + 180) for d, y in FOUR.items() for p in ('true', 'false')}); item('target', 'target_active')
state('grave', {f'base={b},facing={d}': m('grave_ground' if b == 'true' else 'grave_free', 0, y) for d, y in FOUR.items() for b in ('true', 'false')}); item('grave', 'grave_ground')
for k, t in (('active', 'block_breaker_active'), ('inactive', 'block_breaker_inactive')):
    model(f'block/block_breaker_{k}', 'block/cube_bottom_top', {'side': 'block_breaker_side', 'bottom': 'block_breaker_back', 'top': t})
state('block_breaker', {f'facing={d},powered={p}': m('block_breaker_active' if p == 'true' else 'block_breaker_inactive', x, y) for d, (x, y) in SIX.items() for p in ('true', 'false')}); item('block_breaker', 'block_breaker_inactive')
model('block/block_placer', 'block/cube_bottom_top', {'side': 'block_placer_side', 'bottom': 'block_placer_back', 'top': 'block_placer_front'}); six('block_placer', 'block_placer'); item('block_placer', 'block_placer')
six('item_dropper', 'item_dropper'); item('item_dropper', 'item_dropper')
state('auto_anvil', {'axis=x': m('auto_anvil'), 'axis=z': m('auto_anvil', 0, 270)}); item('auto_anvil', 'auto_anvil')
simple('auto_enchantment_table', 'auto_enchantment_table'); item('auto_enchantment_table', 'auto_enchantment_table')
model('block/xp_bottler', 'block/cube', {'particle': 'xp_bottler_front', 'down': 'xp_bottler_bottom', 'up': 'xp_bottler_top', 'north': 'xp_bottler_front', 'south': 'xp_bottler_back', 'east': 'xp_bottler_sides', 'west': 'xp_bottler_sides'})
model('block/drawing_table', 'block/cube', {'particle': 'drawing_table', 'down': 'drawing_table', 'up': 'drawing_table_top', 'north': 'drawing_table_front', 'south': 'drawing_table', 'east': 'drawing_table', 'west': 'drawing_table'})
save(f'{A}/models/block/donation_station.json', {'parent': 'minecraft:block/block', 'loader': 'forge:obj', 'model': 'openblocks:models/block/piggy.obj', 'flip_v': True, 'textures': {'particle': 'openblocks:block/donation_station'}})
for b, off in (('xp_bottler', 0), ('drawing_table', 0), ('donation_station', 0), ('xp_drain', 0), ('xp_shower', 180), ('paint_can', 0), ('paint_mixer', 0)):
    four(b, b, off); item(b, b)
state('trophy', {f'facing={d}': m('trophy_base', 0, y) for d, y in FOUR.items()})
simple('golden_egg', 'egg'); item('golden_egg', 'egg')
simple('cannon', 'cannon_empty'); save(f'{A}/models/block/cannon_empty.json', {'textures': {'particle': 'openblocks:block/cannon'}, 'elements': []})
model('block/village_active', 'openblocks:block/village', {'side': 'village_side_active', 'back': 'village_back_active'})
state('village_highlighter', {f'facing={d},powered={p}': m('village_active' if p == 'true' else 'village', 0, y) for d, y in FOUR.items() for p in ('true', 'false')}); item('village_highlighter', 'village')

# caminho: o modelo original sorteava as pedras pela posição; aqui são 32 variações fixas
class JRandom:
    def __init__(s, seed): s.s = (seed ^ 0x5DEECE66D) & ((1 << 48) - 1)
    def next(s, b): s.s = (s.s * 0x5DEECE66D + 0xB) & ((1 << 48) - 1); return s.s >> (48 - b)
    def double(s): return ((s.next(26) << 27) + s.next(27)) / float(1 << 53)
def path_model(name, seed):
    r = JRandom(seed); boxes = []
    for _ in range(10):
        w = r.double() * 0.3 + 0.1; l = r.double() * 0.3 + 0.1; x = r.double() * (1 - w); z = r.double() * (1 - l)
        b = (x, z, x + w, z + l)
        if any(b[0] < c[2] and b[2] > c[0] and b[1] < c[3] and b[3] > c[1] for c in boxes): break
        boxes.append(b)
    faces = lambda: {d: {'texture': '#tex0', **({'cullface': 'down'} if d == 'down' else {})} for d in ('up', 'down', 'north', 'south', 'east', 'west')}
    save(f'{A}/models/block/{name}.json', {'parent': 'minecraft:block/thin_block', 'textures': {'particle': 'openblocks:block/path', 'tex0': 'openblocks:block/path'}, 'elements': [{'from': [round(b[0] * 16, 3), 0, round(b[1] * 16, 3)], 'to': [round(b[2] * 16, 3), 1, round(b[3] * 16, 3)], 'faces': faces()} for b in boxes]})
path_model('path_inventory', -5077139222181326242); item('path', 'path_inventory')
for i in range(32): path_model(f'path_{i}', 7919 * i + 13)
state('path', {'': [m(f'path_{i}') for i in range(32)]})

# atlas: texturas de modelos usadas por modelos de item
save(f'{OUT}/assets/minecraft/atlases/blocks.json', {'sources': [{'type': 'single', 'resource': f'openblocks:models/luggage_{a}_{b}'} for a in ('normal', 'special') for b in ('body', 'leg')] + [{'type': 'single', 'resource': r} for r in ('openblocks:models/paint_mixer', 'minecraft:font/ascii')]})

# ---------------------------------------------------------------- receitas
GENERIC = ['glider_wing', 'beam', 'crane_engine', 'crane_magnet', 'miracle_magnet', 'line', 'map_controller', 'map_memory', 'cursor', 'assistant_base', 'unprepared_stencil', 'sketching_pencil']
ORE = {'blockGlass': 'forge:glass', 'blockGlassColorless': 'forge:glass/colorless', 'blockRedstone': 'forge:storage_blocks/redstone', 'chestWood': 'forge:chests/wooden', 'cobblestone': 'forge:cobblestone', 'dustGlowstone': 'forge:dusts/glowstone', 'dustRedstone': 'forge:dusts/redstone', 'gemDiamond': 'forge:gems/diamond', 'gemEmerald': 'forge:gems/emerald', 'gemLapis': 'forge:gems/lapis', 'ingotGold': 'forge:ingots/gold', 'ingotIron': 'forge:ingots/iron', 'nuggetGold': 'forge:nuggets/gold', 'paneGlass': 'forge:glass_panes', 'plankWood': 'minecraft:planks', 'slimeball': 'forge:slimeballs', 'stickWood': 'forge:rods/wooden', 'stone': 'forge:stone'}
def newid(i, d):
    c = lambda s: f'{COLORS[d]}_{s}'
    return {
        'minecraft:wool': lambda: 'minecraft:' + c('wool'), 'minecraft:carpet': lambda: 'minecraft:' + c('carpet'),
        'openblocks:elevator': lambda: 'openblocks:' + c('elevator'), 'openblocks:elevator_rotating': lambda: 'openblocks:' + c('rotating_elevator'),
        'openblocks:flag': lambda: 'openblocks:' + c('flag'), 'openblocks:generic': lambda: 'openblocks:' + GENERIC[d], 'openblocks:generic_unstackable': lambda: 'openblocks:pointer',
        'openblocks:sky': lambda: 'openblocks:sky' + ('_inverted' if d else ''), 'openblocks:imaginary': lambda: 'openblocks:' + ('crayon' if d else 'pencil'),
        'minecraft:coal': lambda: {0: 'minecraft:coal', 1: 'minecraft:charcoal', 32767: '#minecraft:coals'}[d],
        'minecraft:dye': lambda: {3: 'minecraft:cocoa_beans'}[d], 'minecraft:stone_slab': lambda: 'minecraft:smooth_stone_slab',
        'minecraft:fence': lambda: '#minecraft:wooden_fences', 'minecraft:trapdoor': lambda: '#minecraft:wooden_trapdoors', 'minecraft:wooden_button': lambda: '#minecraft:wooden_buttons',
    }.get(i, lambda: i)()
def ing(x):
    if isinstance(x, list): return [ing(y) for y in x]
    if x['type'] == 'forge:ore_dict':
        o = x['ore']
        if o == 'craftingTableWood': return {'item': 'minecraft:crafting_table'}
        if o.startswith('dye'): return {'tag': 'forge:dyes/' + re.sub(r'(?<!^)([A-Z])', r'_\1', o[3:]).lower()}
        return {'tag': ORE[o]}
    n = newid(x['item'], x.get('data', 0))
    return {'tag': n[1:]} if n[0] == '#' else {'item': n}
def res(r):
    n = newid(r['item'], r.get('data', 0)); o = {'item': n}
    if r.get('count', 1) != 1: o['count'] = r['count']
    if 'nbt' in r: o['nbt'] = r['nbt']
    if r['item'] == 'openblocks:golden_eye': o['nbt'] = {'Damage': r['data']}
    return o
def recipe(r):
    if r['type'] == 'openmods:enchanting':
        o = recipe(r['source'])
        o['result'] = {'item': 'minecraft:enchanted_book', 'nbt': {'StoredEnchantments': [{'id': k, 'lvl': v} for k, v in r['enchantments'].items()]}}
        return o
    o = {'type': {'forge:ore_shaped': 'minecraft:crafting_shaped', 'forge:ore_shapeless': 'minecraft:crafting_shapeless'}[r['type']], 'category': 'misc'}
    if 'group' in r: o['group'] = r['group']
    if 'pattern' in r: o['pattern'] = r['pattern']; o['key'] = {k: ing(v) for k, v in r['key'].items()}
    else: o['ingredients'] = [ing(v) for v in r['ingredients']]
    o['result'] = res(r['result'])
    return o
for f in sorted(os.listdir(f'{OB}/recipes')):
    if f.startswith('miracle_magnet'): continue  # o item só existia com o OpenPeripheral
    if f.startswith('_'): continue
    r = load(f'{OB}/recipes/{f}')
    save(f'{D}/recipes/{f}', recipe(r))

# ---------------------------------------------------------------- loot tables e tags
ROCK = [f'{c}_elevator' for c in COLORS] + [f'{c}_rotating_elevator' for c in COLORS]
SELF = ROCK + [f'{c}_flag' for c in COLORS] + ['ladder', 'guide', 'builder_guide', 'target', 'beartrap', 'sprinkler', 'cannon', 'vacuum_hopper', 'sponge', 'big_button', 'big_button_wood', 'fan', 'xp_bottler', 'village_highlighter', 'path', 'auto_anvil', 'auto_enchantment_table', 'xp_drain', 'block_breaker', 'block_placer', 'item_dropper', 'donation_station', 'paint_mixer', 'canvas', 'canvas_glass', 'projector', 'drawing_table', 'sky', 'sky_inverted', 'xp_shower', 'golden_egg', 'scaffolding', 'heal']
for b in SELF:
    save(f'{D}/loot_tables/blocks/{b}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'openblocks:{b}'}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
save(f'{D}/loot_tables/inject/technicolor_glasses.json', {'type': 'minecraft:chest', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'openblocks:technicolor_glasses', 'weight': 20}, {'type': 'minecraft:empty', 'weight': 80}]}]})
for n in ('tma2', 'oops'):
    a = load(f'{OB}/advancements/{n}.json'); a['display']['icon'] = {'item': {'minecraft:brick': 'minecraft:brick'}.get(a['display']['icon']['item'], a['display']['icon']['item'])}
    save(f'{D}/advancements/{n}.json', a)

# ---------------------------------------------------------------- traduções
ITEMNAMES = {'glasses.pencil': 'pencil_glasses', 'glasses.crayon': 'crayon_glasses', 'glasses.technicolor': 'technicolor_glasses', 'glasses.admin': 'serious_glasses'}
def key(k):
    mm = re.match(r'^(tile|item)\.openblocks\.(.+?)(\.name|\.description)?$', k)
    if mm:
        kind = 'block' if mm[1] == 'tile' else 'item'; n = ITEMNAMES.get(mm[2], mm[2]); suf = '.description' if mm[3] == '.description' else ''
        n = {'sky.normal': 'sky', 'sky.inverted': 'sky_inverted', 'canvasglass': 'canvas_glass_old'}.get(n, n)
        return f'{kind}.openblocks.{n}{suf}'
    mm = re.match(r'^entity\.openblocks\.(.+)\.name$', k)
    if mm: return 'entity.openblocks.' + {'block': 'mounted_block'}.get(mm[1], mm[1])
    return {'fluid.openblocks.xp_juice': 'fluid_type.openblocks.xp_juice', 'enchantment.openblocks.laststand': 'enchantment.openblocks.last_stand', 'enchantment.openblocks.flimflam': 'enchantment.openblocks.flim_flam', 'entity.Villager.audiophile': 'entity.minecraft.villager.openblocks.audiophile'}.get(k, k.replace('openmodslib.', 'openblocks.lib.'))
def lang(path, only=None):
    o = {}
    if not os.path.exists(path): return o
    for l in open(path, encoding='utf-8'):
        l = l.rstrip('\r\n')
        if '=' not in l or l.lstrip().startswith('#'): continue
        k, v = l.split('=', 1); k = k.strip()
        if only and not re.match(only, k): continue
        v = v.replace('\\n', '\n')
        # o formato de tradução atual só aceita %s: os números são formatados no código
        v = re.sub(r'%(?:\d+\$)?[0-9.]*[dfcX]', '%s', v)
        o[key(k)] = v
    return o
EXTRAS = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'textos_extras.json'), encoding='utf-8'))
for f in sorted(os.listdir(f'{OB}/lang')):
    n = f[:-5]
    o = lang(f'{OM}/lang/{f}', r'openmodslib\.(color|book|gui|structure)')
    o.update(lang(f'{OB}/lang/{f}'))
    if n in ('en_us', 'pt_br'):  # textos que o original não tinha
        o.update({k: v[n] for k, v in EXTRAS.items() if v.get(n) and k not in o})
    save(f'{A}/lang/{n}.json', o)
print('ok')
