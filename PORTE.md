# Porte do OpenBlocks para Minecraft 1.20.1 (Forge 47.4.x)

Origem: OpenBlocks 1.8.1 e OpenModsLib (OpenMods team, licença MIT), ramo `master` (1.12.2).
O ramo `1.16` deles só tinha escadas, guias, elevadores, tanque, funil de vácuo e slimalyzer prontos; serviu de consulta.

Situação: **pronto** = portado e coberto por teste ou foto; **parcial** = funciona, com a diferença descrita; **fora** = não portado.

## Blocos

| Id original | Id no porte | Situação |
|---|---|---|
| elevator | `<cor>_elevator` | pronto |
| elevator_rotating | `<cor>_rotating_elevator` | pronto |
| ladder | ladder | pronto |
| rope_ladder | rope_ladder | pronto |
| scaffolding | scaffolding | pronto |
| sponge | sponge | pronto |
| big_button, big_button_wood | iguais | pronto |
| path | path | pronto |
| flag | `<cor>_flag` | pronto |
| tank | tank | pronto |
| xp_drain, xp_bottler, xp_shower | iguais | pronto |
| vacuum_hopper | igual | pronto |
| sprinkler | igual | pronto |
| auto_anvil, auto_enchantment_table | iguais | pronto |
| block_breaker, block_placer, item_dropper | iguais | pronto |
| fan, cannon, target, beartrap, heal | iguais | pronto |
| grave | igual | pronto |
| trophy | igual | pronto |
| golden_egg | igual | pronto |
| paint_can, paint_mixer, canvas, canvas_glass, drawing_table | iguais | pronto |
| imaginary | itens `pencil` e `crayon` | pronto |
| sky | sky, sky_inverted | parcial: mostra uma cópia do céu sem nuvens; com pacote de shaders ativo, usa a textura comum |
| guide, builder_guide | iguais | pronto |
| village_highlighter | igual | parcial: vilas por portas não existem mais; vila = sino + camas em até 48 blocos |
| projector | igual | pronto |
| donation_station | igual | pronto |

## Itens

| Item | Situação |
|---|---|
| hang_glider, glider_wing | pronto |
| sleeping_bag | pronto |
| sponge_on_a_stick, slimalyzer, pedometer, wrench | pronto |
| xp_bucket, pointer | pronto |
| dev_null, luggage, golden_eye, tasty_clay, cursor, epic_eraser, sonic_glasses | pronto |
| paintbrush, squeegee, stencil, unprepared_stencil, sketching_pencil, glyph | pronto |
| pencil_glasses, crayon_glasses, technicolor_glasses, serious_glasses | pronto |
| crane_backpack, crane_control, crane_engine, crane_magnet, beam, line | pronto |
| cartographer, assistant_base, height_map, empty_map, map_controller, map_memory | pronto |
| info_book | pronto |
| miracle_magnet | fora: no original só existia com o OpenPeripheral instalado |

## Entidades

Todas prontas: hang_glider, luggage, golden_eye, mini_me, block (bloco voador do ovo dourado), xp_orb_no_fly, item_projectile, player_magnet,
mounted_block (bloco levado pela grua), cartographer e glyph. O `magnet` sem dono só era usado pela tartaruga do ComputerCraft: fora.

## Encantamentos

explosive, last_stand, flim_flam com todos os efeitos: prontos. Desligados na configuração, continuam registrados, mas sem efeito e fora da mesa.

## Mecânicas soltas

| Mecânica | Situação |
|---|---|
| Opções de configuração (106) | `config/openblocks-common.toml`, mesmos nomes e padrões |
| Regra `openblocks:spawn_graves` | pronto |
| Comandos de inventário, flim flam e sorte | pronto |
| Aldeão audiófilo | pronto, sorteado ao nascer |
| `disableMobNames` | pronto |
| Óculos technicolor em baús de masmorra | pronto |
| Integração com ComputerCraft/OpenPeripheral (tartaruga com ímã, adaptadores) | fora: dependia de mods que não existem na 1.20.1 |
| Conversão de mundos antigos (DataFixer, ids legados) | fora: mundos da 1.12 não abrem direto na 1.20.1 |

## Diferenças propositais em relação à 1.12.2

- Cores viraram ids separados (elevadores e bandeiras), porque a 1.20.1 não tem metadados.
- Túmulo: nasce no mesmo tick da morte; `minGraveY`/`maxGraveY` contam a partir do fundo e do topo do mundo.
- Bloco com conteúdo levado pela grua nunca vira item: procura lugar livre e, se não houver, espera.
- Ovo dourado, bagagem, funil de vácuo e estêncil: casos em que o original perdia itens ou XP foram fechados.
- Borracha épica devolve 1 item (o original duplicava pilhas).
- Tinta da tela é desenhada com quads prontos; `canvasPoolSize` não tem efeito.
- Mesa de encantamento automática: um item por vez no slot da ferramenta.
- Mapa de altura: alturas abaixo de y=0 aparecem como 0.
- Suporte às balas do Flan's Mod no alvo não foi portado.

## Como trabalhar no projeto

- `tools/converter_recursos.py` converte os recursos originais para `src/generated/resources` (não edite essa pasta à mão).
- `tools/textos_extras.json` guarda textos que o original não tinha; `tools/gerar_tags.py` gera as tags de mineração.
- `tools/gerar_pintura.py` gera os modelos do sistema de pintura em `src/main/resources`.
- `./gradlew build` gera o jar; `./gradlew runGameTestServer` roda os testes de `src/test`.
- `./gradlew runClient -Pcenas=todas` monta cenas de teste e salva fotos em `run-cenas/screenshots`.
