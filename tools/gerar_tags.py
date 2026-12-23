#!/usr/bin/env python3
"""Gera as tags de ferramenta de mineração em src/generated/resources.

Rode depois de converter_recursos.py. "required: false" evita erro se algum bloco for retirado.
"""
import json, pathlib

CORES = "white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black".split()
PICARETA = [f"{c}_{t}" for t in ("elevator", "rotating_elevator") for c in CORES] + """
auto_anvil auto_enchantment_table beartrap block_breaker block_placer item_dropper cannon donation_station
guide builder_guide heal paint_mixer tank target trophy vacuum_hopper village_highlighter xp_bottler xp_shower
projector sky sky_inverted fan sprinkler xp_drain""".split()
MACHADO = "ladder drawing_table sponge big_button_wood".split()
PA = "grave path golden_egg".split()

raiz = pathlib.Path(__file__).resolve().parent.parent / "src/generated/resources/data/minecraft/tags/blocks/mineable"
raiz.mkdir(parents=True, exist_ok=True)
for nome, blocos in (("pickaxe", PICARETA), ("axe", MACHADO), ("shovel", PA)):
    valores = [{"id": f"openblocks:{b}", "required": False} for b in blocos]
    (raiz / f"{nome}.json").write_text(json.dumps({"values": valores}, indent=1) + "\n")
