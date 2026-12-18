# Arcana — Forge 1.20.1 — hoja de ruta

Alcance: 100 estructuras (jefes, defensores y loot propios), sistema de magia, 5 dimensiones con portales,
75 armas exclusivas, mobs/ítems/biomas nuevos.

Principio: todo el contenido repetible es **data-driven** (JSON validado por codec); el código solo implementa
mecánicas reutilizables. Cada estructura = un JSON + una loot table + (opcional) un NBT.

| Fase | Entregable | Criterio de hecho |
|------|-----------|-------------------|
| 0 | Esqueleto Forge, registro, formato `SiteDefinition` | `./gradlew build` y `runClient` arrancan |
| 1 | Sistema de magia (maná, hechizos registrables, foci) | 3 hechizos jugables |
| 2 | Estructura piloto completa (gen por bioma, jefe, guardias, loot) | Se genera y se completa en survival |
| 3 | Dimensión piloto + portal | Ida y vuelta estable |
| 4+ | Tandas de 10 estructuras / ~15 armas / 1 dimensión | Tests de datos pasan |
