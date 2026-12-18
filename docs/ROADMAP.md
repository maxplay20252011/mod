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

## Añadido por petición del usuario
- **Mejorar las estructuras ya existentes** ("están medio viejas"). Interpretación provisional: las estructuras
  vanilla de Minecraft (aldeas, templos, fortalezas, etc.). Pendiente de confirmar cuáles y qué significa "mejorar"
  (más grandes, más variedad, nuevos jefes/loot, o rediseño estético). Vía técnica: sobrescribir template pools y
  structure sets por datapack, sin tocar código, e inyectar jefes/loot con el mismo formato `SiteDefinition`.
- ✅ **Colocación manual en creativo** (hecho; `StructurePlacer` + `ManualPlacement`): comando `/arcana place <site>` y un ítem "Colocador de
  estructuras" solo creativo. Ambos leen `SiteManager`, así cada estructura nueva queda disponible sin código extra.
  Decidir cómo se maneja el terreno irregular o chunks sin cargar (colocar entera vs. rechazar con aviso).

## Requisito de calidad (todas las estructuras): interiores muy bien decorados
Una estructura no se da por terminada si el interior es una caja vacía con un cofre. Checklist mínimo por estructura:
- Iluminación coherente con el tema (nada de salas a oscuras salvo que sea intencional).
- Al menos 3 zonas distinguibles (entrada, sala principal/jefe, estancia secundaria o tesoro).
- Mobiliario y atrezzo temáticos (estanterías, mesas de trabajo, flora/coral, cadenas, vidrieras...), suelo con diseño.
- Varios contenedores con loot temático; el loot del jefe aparte.
- Variación determinista por posición (hash) para que no se vea repetido.
Referencia: `SunkenObservatory` (biblioteca, telescopio, linternas con cadenas, taracea de suelo, vidrieras).

## Estado
- Fase 0 ✅, Fase 1 (magia) ✅, Fase 2 (estructura piloto) ✅ verificada en servidor dedicado
  (generación natural en océano profundo, jefe + guardias, loot).
- Colocación manual ✅: `/arcana place <site> [x y z]` y el ítem "Colocador de estructuras" (agachado = cambiar,
  clic derecho = colocar encima del bloque; solo creativo). **Contrato para cada estructura nueva:** si
  `ManualPlacement.active()`, anclarse en `ManualPlacement.origin()` y saltarse comprobaciones de bioma/profundidad.
- Fase 3 ✅ (piloto): dimensión `arcana:umbral_realm` (noche eterna, bioma `umbral_plains`) + portal arcano.
  Marco = bloques `arcane_frame` (4 prismarina + 1 fragmento, receta shapeless), rectángulo interior 2..21 x 3..21,
  se enciende con clic derecho con un fragmento arcano. Viaje 1:1 en X/Z; busca portal existente en ±8 (toda la
  columna) y si no, construye plataforma + portal. `/arcana portal <x y z>` construye uno de llegada.
  Pendiente: generación propia del terreno (noise_settings/bloques temáticos), estructuras de la dimensión,
  clima/partículas del portal, cooldown de supervivencia, las otras 4 dimensiones.
- **Primera tanda ✅ (10 estructuras)** — motor genérico `arcana:site` (`worldgen/site/*`: arquetipos tower/hall/courtyard/crypt) +
  jefes data-driven (`boss/BossLogic`: slam, aura, lightning, teleport, pull, fire, summon con umbral o temporizado).
  Contenido generado por `tools/gen_sites.py` (re-ejecutar tras editarlo; sobrescribe los JSON de sites, worldgen y loot):
  `withered_sorcerer_tower`, `skeleton_king_crypt`, `sunscorched_pharaoh_temple`, `frost_queen_citadel`, `ember_forge_hall`,
  `jungle_serpent_sanctum`, `swamp_witch_hollow`, `storm_lord_spire`, `drowned_corsair_cove`, `dwarven_deep_halls`.
  Verificado en servidor dedicado: `/arcana place` de las 10 (jefe con nombre, guardias, cofres), cortes con `/arcana slice`,
  y generación natural con `locate` (1–6 km del origen tras ajustar el espaciado por rareza del bioma).
  Pendiente: habilidades de jefe probadas solo por compilación (no combatidas con jugador real), cofres con loot no
  inspeccionados por NBT, sin pruebas visuales. Los cuerpos de los jefes son mobs vanilla con stats/equipo/habilidades
  (no modelos propios). Terreno: se exige variación de altura <= 7 y no bajo el agua, así que en dunas/montaña escarpada
  salen menos.

- **Rehacer vanilla (lote 1) ✅**: se anulan los `structure_set` vanilla `desert_pyramids`, `igloos`, `jungle_temples` y
  `swamp_huts` (override en `data/minecraft/...`, generado por `tools/gen_sites.py`) y los sustituyen
  `sunscorched_pharaoh_temple`, `frost_queen_citadel`, `jungle_serpent_sanctum`, `swamp_witch_hollow` en los mismos biomas.
  Verificado con `locate`: las vanilla ya no aparecen, las aldeas siguen. Efectos colaterales a tener en cuenta: se pierden
  las trampas/loot vanilla de templos y los spawns de brujas ligados a la choza del pantano (granjas de brujas).
  Pendiente de decidir: pillager outpost, woodland mansion, monumento oceánico, ruinas/naufragios, ruined portals, aldeas.
- **Rehacer vanilla (lote 2) ✅**: anulados `pillager_outposts` y `woodland_mansions`; los sustituyen `pillager_warlord_keep`
  (patio amurallado, jefe pillager con invocación de vindicadores/ravager) y `blackwood_manor` (sala grande, jefe vindicator;
  el tótem de la inmortalidad sigue obtenible en su loot). Verificado: `locate` vanilla ausente, nuestras a 0,8 y 4,8 km;
  colocación manual con jefe. **Limitación honesta:** la mansión es una sala única grande, mucho menos compleja que la
  vanilla (decenas de habitaciones) — necesita un arquetipo "mansion" multi-sala para estar a la altura. Pendiente: monumento
  oceánico, ruinas submarinas y naufragios (el motor aún exige estar sobre el nivel del mar), ruined portals, aldeas, mineshafts.
