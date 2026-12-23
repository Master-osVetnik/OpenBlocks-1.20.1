# OpenBlocks para Minecraft 1.20.1 (porte não oficial)

Porte **não oficial** do [OpenBlocks](https://github.com/OpenMods/OpenBlocks), do **OpenMods Team**, para Minecraft Forge 1.20.1. Portado por [Master-osVetnik](https://github.com/Master-osVetnik).

Este projeto não é feito, mantido nem apoiado pelo OpenMods Team. Problemas deste porte devem ser relatados aqui, não a eles.

*Unofficial port of OpenBlocks to Minecraft Forge 1.20.1. Not affiliated with or supported by the OpenMods Team.*

## O que tem

Elevadores, asa-delta, túmulos, tanques, guindaste, bagagem, escadas de corda, andaimes, saco de dormir, sistema de pintura, guias de construção, projetor de mapas, troféus, encantamentos e o restante do mod.

A base foi o OpenBlocks 1.8.1 (Minecraft 1.12.2) com o [OpenModsLib](https://github.com/OpenMods/OpenModsLib). As partes necessárias do OpenModsLib já estão incluídas; não é preciso instalá-lo.

A lista completa do que foi portado, do que ficou de fora e do que mudou está em [PORTE.md](PORTE.md).

## Requisitos

- Minecraft 1.20.1
- Forge 47 (testado na 47.4.28)
- Java 17

Precisa estar instalado no servidor e em todos os jogadores. Mundos da 1.12.2 não abrem direto nesta versão.

## Compilar

Este repositório tem só o código, sem arquivo pronto para instalar.

```
./gradlew build               # gera o mod em build/libs
./gradlew runGameTestServer   # testes automáticos dentro do jogo
```

## Licença e créditos

Licença **MIT**, a mesma do original: veja [LICENSE](LICENSE). O código, as texturas, os modelos e os sons originais são do OpenMods Team (Mikeemoo, boq, NeverCast e colaboradores).
