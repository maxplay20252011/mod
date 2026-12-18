#!/usr/bin/env python3
"""Genera los JSON de las estructuras (sites, worldgen, loot) a partir de las definiciones de este fichero.
Uso: python3 tools/gen_sites.py  (desde la raíz del repo). Sobrescribe los ficheros generados."""
import json, os

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "data", "arcana")

def w(path, obj):
    p = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")

def D(block, weight=1, **props):
    e = {"block": "minecraft:" + block, "weight": weight}
    if props: e["props"] = {k: str(v).lower() for k, v in props.items()}
    return e

def M(s): return "minecraft:" + s

def loot_table(kind, entries, rolls=(3, 6), extra=None):
    """entries: [(item, weight, min, max)]"""
    pools = [{"rolls": {"min": rolls[0], "max": rolls[1]}, "entries": [
        {"type": "minecraft:item", "name": it, "weight": wt,
         "functions": [{"function": "minecraft:set_count", "count": {"min": lo, "max": hi}}]} for it, wt, lo, hi in entries]}]
    if extra: pools += extra
    return {"type": kind, "pools": pools}

SHARD = ("arcana:arcane_shard", 10, 1, 4)

SITES = {}

SITES["withered_sorcerer_tower"] = dict(
    theme="Torre del Hechicero Marchito", biome="#minecraft:is_forest", step="surface_structures", spacing=(32, 12), tier=2,
    build=dict(archetype="tower", radius=6, floors=3, chests=3, density=90,
        palette={"wall": M("mossy_stone_bricks"), "wall_alt": M("stone_bricks"), "wall_crack": M("cracked_stone_bricks"),
                 "floor": M("dark_oak_planks"), "floor_alt": M("spruce_planks"), "pillar": M("stripped_dark_oak_log"),
                 "roof": M("deepslate_tiles"), "trim": M("stripped_dark_oak_log"), "light": M("shroomlight"),
                 "window": M("purple_stained_glass"), "foundation": M("cobblestone"), "carpet": M("purple_carpet")},
        decor=dict(
            floor=[D("cauldron", 2), D("brewing_stand", 1), D("flower_pot", 2), D("cobweb", 3), D("amethyst_cluster", 1), D("skeleton_skull", 1)],
            edge=[D("bookshelf", 6), D("chiseled_bookshelf", 2), D("barrel", 2), D("lectern", 1), D("crafting_table", 1)],
            ceiling=[D("soul_lantern", 3, hanging=True), D("cobweb", 3)],
            centerpiece=[M("obsidian"), M("enchanting_table")],
            dais=[M("crying_obsidian"), M("crying_obsidian"), M("end_rod")])),
    bosses=[dict(entity="minecraft:evoker", boss=dict(name="Hechicero Marchito", health=160, damage=10, armor=6, color="purple", xp=120,
        equipment={"mainhand": M("blaze_rod")},
        abilities=[dict(type="summon", entity="minecraft:vex", count=3, threshold=0.5),
                   dict(type="lightning", interval=160, radius=16),
                   dict(type="aura", effect=M("weakness"), radius=10, amount=0),
                   dict(type="teleport", interval=200)]))],
    guards=[("minecraft:witch", 1, 2), ("minecraft:vindicator", 2, 3)],
    loot=[SHARD, ("minecraft:experience_bottle", 12, 2, 6), ("minecraft:ender_pearl", 8, 1, 3), ("minecraft:golden_apple", 3, 1, 1),
          ("minecraft:emerald", 10, 2, 6), ("minecraft:book", 8, 1, 4), ("minecraft:name_tag", 4, 1, 1), ("minecraft:ender_eye", 3, 1, 2)],
    boss_loot=[("arcana:arcane_shard", 20, 6, 10), ("minecraft:experience_bottle", 15, 6, 12), ("minecraft:ender_pearl", 8, 2, 5),
               ("minecraft:enchanted_golden_apple", 1, 1, 1), ("minecraft:totem_of_undying", 2, 1, 1)])

SITES["skeleton_king_crypt"] = dict(
    theme="Cripta del Rey Esquelético", biome="#minecraft:is_hill", step="underground_structures", spacing=(28, 10), tier=3,
    build=dict(archetype="crypt", depth=14, chests=5, density=70,
        palette={"wall": M("deepslate_bricks"), "wall_alt": M("polished_deepslate"), "wall_crack": M("cracked_deepslate_bricks"),
                 "floor": M("polished_deepslate"), "floor_alt": M("deepslate_tiles"), "pillar": M("bone_block"),
                 "roof": M("deepslate_bricks"), "trim": M("chiseled_deepslate"), "light": M("verdant_froglight"),
                 "window": M("glass"), "foundation": M("deepslate"), "carpet": M("black_carpet")},
        decor=dict(
            floor=[D("skeleton_skull", 3), D("cobweb", 3), D("bone_block", 2), D("candle", 2), D("soul_campfire", 1)],
            edge=[D("barrel", 1), D("cobweb", 3), D("bone_block", 2), D("skeleton_skull", 2), D("deepslate_brick_wall", 2), D("coal_block", 1)],
            ceiling=[D("soul_lantern", 3, hanging=True), D("cobweb", 3)],
            tomb=[M("polished_blackstone"), M("skeleton_skull")],
            dais=[M("gilded_blackstone"), M("gilded_blackstone"), M("soul_lantern")])),
    bosses=[dict(entity="minecraft:wither_skeleton", boss=dict(name="Rey Esquelético", health=220, damage=14, armor=10, color="white", xp=200,
        equipment={"mainhand": M("iron_sword"), "head": M("golden_helmet"), "chest": M("iron_chestplate")},
        abilities=[dict(type="summon", entity="minecraft:skeleton", count=4, threshold=0.66),
                   dict(type="summon", entity="minecraft:skeleton", count=4, threshold=0.33),
                   dict(type="slam", interval=120, radius=6, amount=8),
                   dict(type="aura", effect=M("slowness"), radius=8, amount=0)]))],
    guards=[("minecraft:skeleton", 5, 8), ("minecraft:zombie", 2, 3)],
    loot=[SHARD, ("minecraft:bone", 20, 4, 12), ("minecraft:arrow", 15, 8, 24), ("minecraft:iron_ingot", 12, 2, 6), ("minecraft:gold_ingot", 8, 2, 5),
          ("minecraft:diamond", 3, 1, 2), ("minecraft:enchanted_book", 4, 1, 1), ("minecraft:golden_apple", 2, 1, 1), ("minecraft:saddle", 3, 1, 1)],
    boss_loot=[("arcana:arcane_shard", 20, 8, 12), ("minecraft:diamond", 12, 2, 5), ("minecraft:gold_block", 8, 1, 3),
               ("minecraft:wither_skeleton_skull", 4, 1, 1), ("minecraft:netherite_scrap", 3, 1, 2), ("minecraft:enchanted_golden_apple", 1, 1, 1)])

SITES["sunscorched_pharaoh_temple"] = dict(
    theme="Templo del Faraón Abrasado", biome="#minecraft:has_structure/desert_pyramid", step="surface_structures", spacing=(24, 10), tier=3,
    build=dict(archetype="hall", half_x=9, half_z=14, chests=4, density=60,
        palette={"wall": M("sandstone"), "wall_alt": M("cut_sandstone"), "wall_crack": M("smooth_sandstone"),
                 "floor": M("smooth_sandstone"), "floor_alt": M("cut_sandstone"), "pillar": M("chiseled_sandstone"),
                 "roof": M("sandstone"), "trim": M("orange_terracotta"), "light": M("glowstone"),
                 "window": M("orange_stained_glass"), "foundation": M("sandstone"), "carpet": M("red_carpet")},
        decor=dict(
            floor=[D("dead_bush", 2), D("yellow_candle", 2), D("flower_pot", 1), D("gold_block", 1)],
            edge=[D("chiseled_sandstone", 3), D("barrel", 2), D("orange_terracotta", 2), D("gold_block", 1), D("lapis_block", 1), D("cut_sandstone_slab", 2)],
            ceiling=[D("lantern", 3, hanging=True)],
            dais=[M("gold_block"), M("chiseled_sandstone"), M("torch")])),
    bosses=[dict(entity="minecraft:husk", boss=dict(name="Faraón Eterno", health=260, damage=12, armor=8, color="yellow", xp=220,
        equipment={"mainhand": M("golden_sword"), "head": M("golden_helmet"), "chest": M("golden_chestplate")},
        abilities=[dict(type="aura", effect=M("hunger"), radius=12, amount=1),
                   dict(type="summon", entity="minecraft:husk", count=3, interval=400, radius=20),
                   dict(type="slam", interval=150, radius=7, amount=7),
                   dict(type="pull", interval=260, radius=14)]))],
    guards=[("minecraft:husk", 5, 8), ("minecraft:skeleton", 2, 3)],
    loot=[SHARD, ("minecraft:gold_ingot", 14, 3, 8), ("minecraft:emerald", 10, 2, 5), ("minecraft:lapis_lazuli", 12, 4, 12), ("minecraft:diamond", 4, 1, 2),
          ("minecraft:rotten_flesh", 10, 3, 8), ("minecraft:enchanted_book", 3, 1, 1), ("minecraft:golden_apple", 3, 1, 1)],
    boss_loot=[("arcana:arcane_shard", 20, 8, 12), ("minecraft:gold_block", 12, 2, 5), ("minecraft:diamond", 8, 2, 4),
               ("minecraft:emerald_block", 4, 1, 2), ("minecraft:enchanted_golden_apple", 1, 1, 1), ("minecraft:totem_of_undying", 2, 1, 1)])

SITES["frost_queen_citadel"] = dict(
    theme="Ciudadela de la Reina de Escarcha", biome="#minecraft:has_structure/igloo", step="surface_structures", spacing=(24, 10), tier=3,
    build=dict(archetype="courtyard", radius=12, ruin=0.15, chests=4, density=55,
        palette={"wall": M("packed_ice"), "wall_alt": M("blue_ice"), "wall_crack": M("snow_block"),
                 "floor": M("snow_block"), "floor_alt": M("packed_ice"), "pillar": M("quartz_pillar"),
                 "roof": M("blue_ice"), "trim": M("chiseled_quartz_block"), "light": M("sea_lantern"),
                 "window": M("light_blue_stained_glass"), "foundation": M("stone_bricks"), "carpet": M("light_blue_carpet")},
        decor=dict(
            floor=[D("white_candle", 2), D("snow", 3), D("blue_ice", 1)],
            edge=[D("blue_ice", 2), D("quartz_pillar", 2), D("barrel", 2), D("packed_ice", 2)],
            ceiling=[D("lantern", 3, hanging=True)],
            yard=[D("snow", 4), D("blue_ice", 1), D("packed_ice", 2), D("ice", 1), D("lantern", 1)],
            centerpiece=[M("packed_ice"), M("blue_ice"), M("end_rod")],
            dais=[M("quartz_block"), M("chiseled_quartz_block"), M("sea_lantern")])),
    bosses=[dict(entity="minecraft:stray", boss=dict(name="Reina de Escarcha", health=240, damage=11, armor=8, color="blue", xp=220,
        equipment={"mainhand": M("bow"), "head": M("diamond_helmet")},
        abilities=[dict(type="aura", effect=M("slowness"), radius=10, amount=1),
                   dict(type="pull", interval=200, radius=16),
                   dict(type="summon", entity="minecraft:stray", count=3, threshold=0.5),
                   dict(type="slam", interval=140, radius=6, amount=7)]))],
    guards=[("minecraft:stray", 5, 8)],
    loot=[SHARD, ("minecraft:diamond", 4, 1, 2), ("minecraft:iron_ingot", 12, 2, 6), ("minecraft:blue_ice", 8, 4, 12), ("minecraft:snowball", 10, 8, 16),
          ("minecraft:enchanted_book", 3, 1, 1), ("minecraft:golden_apple", 2, 1, 1), ("minecraft:quartz", 12, 4, 10)],
    boss_loot=[("arcana:arcane_shard", 20, 8, 12), ("minecraft:diamond", 12, 2, 5), ("minecraft:blue_ice", 10, 8, 16),
               ("minecraft:enchanted_golden_apple", 1, 1, 1), ("minecraft:netherite_scrap", 3, 1, 2)])

SITES["ember_forge_hall"] = dict(
    theme="Forja de las Brasas", biome="#minecraft:is_badlands", step="surface_structures", spacing=(16, 6), tier=4,
    build=dict(archetype="hall", half_x=8, half_z=13, chests=4, density=60,
        palette={"wall": M("blackstone"), "wall_alt": M("polished_blackstone_bricks"), "wall_crack": M("cracked_polished_blackstone_bricks"),
                 "floor": M("polished_blackstone"), "floor_alt": M("smooth_basalt"), "pillar": M("chiseled_polished_blackstone"),
                 "roof": M("blackstone"), "trim": M("cut_copper"), "light": M("shroomlight"),
                 "window": M("orange_stained_glass"), "foundation": M("blackstone"), "carpet": M("gray_carpet")},
        decor=dict(
            floor=[D("anvil", 1), D("magma_block", 1), D("coal_block", 2), D("cauldron", 2), D("iron_block", 1)],
            edge=[D("blast_furnace", 2), D("smithing_table", 1), D("grindstone", 1), D("anvil", 1), D("iron_block", 2), D("barrel", 1), D("copper_block", 1)],
            ceiling=[D("lantern", 3, hanging=True), D("chain", 2)],
            dais=[M("obsidian"), M("anvil")])),
    bosses=[dict(entity="minecraft:vindicator", boss=dict(name="Maestro Forjador", health=300, damage=16, armor=12, color="red", xp=260,
        equipment={"mainhand": M("diamond_axe"), "head": M("iron_helmet"), "chest": M("iron_chestplate")},
        abilities=[dict(type="fire", interval=140, radius=7, amount=8),
                   dict(type="slam", interval=100, radius=7, amount=10),
                   dict(type="summon", entity="minecraft:vindicator", count=2, threshold=0.5),
                   dict(type="pull", interval=240, radius=12)]))],
    guards=[("minecraft:vindicator", 3, 5), ("minecraft:magma_cube", 2, 3)],
    loot=[SHARD, ("minecraft:iron_ingot", 14, 3, 8), ("minecraft:coal", 14, 6, 14), ("minecraft:diamond", 5, 1, 3), ("minecraft:gold_ingot", 8, 2, 5),
          ("minecraft:copper_ingot", 10, 4, 10), ("minecraft:lava_bucket", 2, 1, 1), ("minecraft:enchanted_book", 3, 1, 1), ("minecraft:iron_axe", 3, 1, 1)],
    boss_loot=[("arcana:arcane_shard", 20, 8, 12), ("minecraft:diamond", 12, 3, 6), ("minecraft:netherite_scrap", 6, 1, 3),
               ("minecraft:iron_block", 8, 2, 5), ("minecraft:enchanted_golden_apple", 1, 1, 1)])

SITES["jungle_serpent_sanctum"] = dict(
    theme="Santuario de la Serpiente", biome="#minecraft:is_jungle", step="surface_structures", spacing=(24, 10), tier=3,
    build=dict(archetype="hall", half_x=9, half_z=12, chests=4, density=60,
        palette={"wall": M("mossy_cobblestone"), "wall_alt": M("mossy_stone_bricks"), "wall_crack": M("cracked_stone_bricks"),
                 "floor": M("mossy_stone_bricks"), "floor_alt": M("stone_bricks"), "pillar": M("chiseled_stone_bricks"),
                 "roof": M("mossy_cobblestone"), "trim": M("stripped_jungle_log"), "light": M("verdant_froglight"),
                 "window": M("lime_stained_glass"), "foundation": M("mossy_cobblestone"), "carpet": M("green_carpet")},
        decor=dict(
            floor=[D("moss_carpet", 4), D("mossy_cobblestone_wall", 2), D("cobweb", 1), D("flowering_azalea", 1)],
            edge=[D("mossy_cobblestone", 3), D("jungle_log", 2), D("barrel", 1), D("moss_block", 3), D("chiseled_stone_bricks", 1)],
            ceiling=[D("lantern", 2, hanging=True), D("hanging_roots", 3)],
            dais=[M("mossy_stone_bricks"), M("chiseled_stone_bricks"), M("lantern")])),
    bosses=[dict(entity="minecraft:zombie", boss=dict(name="Sacerdote Serpiente", health=240, damage=12, armor=6, color="green", xp=200,
        equipment={"mainhand": M("golden_axe"), "head": M("chainmail_helmet")},
        abilities=[dict(type="aura", effect=M("poison"), radius=9, amount=1),
                   dict(type="summon", entity="minecraft:cave_spider", count=4, interval=300, radius=20),
                   dict(type="slam", interval=140, radius=6, amount=7),
                   dict(type="pull", interval=240, radius=14)]))],
    guards=[("minecraft:zombie", 4, 6), ("minecraft:cave_spider", 3, 5), ("minecraft:spider", 2, 3)],
    loot=[SHARD, ("minecraft:emerald", 10, 2, 6), ("minecraft:gold_ingot", 8, 2, 5), ("minecraft:bamboo", 10, 4, 12), ("minecraft:cocoa_beans", 10, 4, 10),
          ("minecraft:diamond", 4, 1, 2), ("minecraft:string", 12, 4, 10), ("minecraft:enchanted_book", 3, 1, 1), ("minecraft:golden_apple", 2, 1, 1)],
    boss_loot=[("arcana:arcane_shard", 20, 8, 12), ("minecraft:emerald_block", 6, 1, 3), ("minecraft:diamond", 10, 2, 5),
               ("minecraft:golden_apple", 8, 1, 3), ("minecraft:enchanted_golden_apple", 1, 1, 1), ("minecraft:totem_of_undying", 2, 1, 1)])

SITES["swamp_witch_hollow"] = dict(
    theme="Hondonada de la Bruja Madre", biome="#minecraft:has_structure/swamp_hut", step="surface_structures", spacing=(14, 5), tier=2,
    build=dict(archetype="courtyard", radius=12, ruin=0.25, chests=4, density=60,
        palette={"wall": M("mud_bricks"), "wall_alt": M("packed_mud"), "wall_crack": M("mossy_cobblestone"),
                 "floor": M("packed_mud"), "floor_alt": M("mud_bricks"), "pillar": M("mangrove_log"),
                 "roof": M("mangrove_planks"), "trim": M("stripped_mangrove_log"), "light": M("shroomlight"),
                 "window": M("green_stained_glass"), "foundation": M("mud_bricks"), "carpet": M("green_carpet")},
        decor=dict(
            floor=[D("flower_pot", 2), D("cobweb", 3), D("candle", 2), D("cauldron", 1)],
            edge=[D("cauldron", 3), D("barrel", 2), D("brewing_stand", 1), D("bookshelf", 2), D("crafting_table", 1)],
            ceiling=[D("soul_lantern", 2, hanging=True), D("cobweb", 3)],
            yard=[D("moss_carpet", 4), D("mangrove_roots", 2), D("cobweb", 2), D("cauldron", 1), D("pumpkin", 1), D("brown_mushroom_block", 1)],
            centerpiece=[M("stripped_mangrove_log"), M("soul_lantern")],
            dais=[M("mud_bricks"), M("cauldron")])),
    bosses=[dict(entity="minecraft:witch", boss=dict(name="Bruja Madre del Pantano", health=200, damage=8, armor=4, color="green", xp=180,
        abilities=[dict(type="aura", effect=M("poison"), radius=12, amount=1),
                   dict(type="summon", entity="minecraft:witch", count=2, threshold=0.5),
                   dict(type="teleport", interval=180),
                   dict(type="slam", interval=160, radius=5, amount=6)]))],
    guards=[("minecraft:witch", 2, 3), ("minecraft:zombie", 3, 5), ("minecraft:slime", 2, 3)],
    loot=[SHARD, ("minecraft:glass_bottle", 10, 2, 6), ("minecraft:spider_eye", 10, 2, 6), ("minecraft:redstone", 12, 4, 12), ("minecraft:glowstone_dust", 10, 3, 8),
          ("minecraft:potion", 4, 1, 1), ("minecraft:slime_ball", 8, 2, 6), ("minecraft:emerald", 6, 1, 4), ("minecraft:golden_apple", 2, 1, 1)],
    boss_loot=[("arcana:arcane_shard", 20, 6, 10), ("minecraft:experience_bottle", 14, 6, 12), ("minecraft:blaze_powder", 8, 3, 6),
               ("minecraft:enchanted_golden_apple", 1, 1, 1), ("minecraft:totem_of_undying", 2, 1, 1)])

SITES["storm_lord_spire"] = dict(
    theme="Aguja del Señor de la Tormenta", biome="#minecraft:is_savanna", step="surface_structures", spacing=(20, 8), tier=4,
    build=dict(archetype="tower", radius=7, floors=4, chests=4, density=80,
        palette={"wall": M("calcite"), "wall_alt": M("quartz_bricks"), "wall_crack": M("cracked_stone_bricks"),
                 "floor": M("smooth_quartz"), "floor_alt": M("quartz_bricks"), "pillar": M("quartz_pillar"),
                 "roof": M("oxidized_copper"), "trim": M("cut_copper"), "light": M("sea_lantern"),
                 "window": M("glass"), "foundation": M("stone_bricks"), "carpet": M("white_carpet")},
        decor=dict(
            floor=[D("lightning_rod", 2), D("copper_block", 1), D("candle", 2), D("amethyst_cluster", 1), D("lantern", 1)],
            edge=[D("copper_block", 1), D("lightning_rod", 2), D("chiseled_bookshelf", 2), D("bookshelf", 2), D("barrel", 1)],
            ceiling=[D("lantern", 3, hanging=True), D("chain", 1)],
            centerpiece=[M("copper_block"), M("cut_copper"), M("lightning_rod")],
            dais=[M("quartz_pillar"), M("chiseled_quartz_block"), M("lightning_rod")])),
    bosses=[dict(entity="minecraft:illusioner", boss=dict(name="Señor de la Tormenta", health=240, damage=10, armor=6, color="blue", xp=240,
        equipment={"mainhand": M("lightning_rod")},
        abilities=[dict(type="lightning", interval=100, radius=20),
                   dict(type="teleport", interval=140),
                   dict(type="summon", entity="minecraft:vex", count=3, threshold=0.5),
                   dict(type="slam", interval=160, radius=6, amount=8)]))],
    guards=[("minecraft:pillager", 3, 5), ("minecraft:vex", 2, 4)],
    loot=[SHARD, ("minecraft:copper_ingot", 12, 4, 12), ("minecraft:lightning_rod", 6, 1, 3), ("minecraft:amethyst_shard", 10, 3, 9), ("minecraft:diamond", 4, 1, 2),
          ("minecraft:quartz", 10, 4, 10), ("minecraft:enchanted_book", 4, 1, 1), ("minecraft:golden_apple", 2, 1, 1), ("minecraft:spyglass", 3, 1, 1)],
    boss_loot=[("arcana:arcane_shard", 20, 8, 12), ("minecraft:diamond", 10, 3, 6), ("minecraft:copper_block", 8, 3, 8),
               ("minecraft:trident", 4, 1, 1), ("minecraft:enchanted_golden_apple", 1, 1, 1), ("minecraft:totem_of_undying", 3, 1, 1)])

SITES["drowned_corsair_cove"] = dict(
    theme="Cala del Corsario Ahogado", biome="#minecraft:is_beach", step="surface_structures", spacing=(12, 4), tier=2,
    build=dict(archetype="courtyard", radius=11, ruin=0.3, chests=4, density=60,
        palette={"wall": M("spruce_planks"), "wall_alt": M("dark_oak_planks"), "wall_crack": M("stripped_dark_oak_log"),
                 "floor": M("spruce_planks"), "floor_alt": M("dark_oak_planks"), "pillar": M("dark_oak_log"),
                 "roof": M("dark_oak_planks"), "trim": M("stripped_spruce_log"), "light": M("sea_lantern"),
                 "window": M("glass"), "foundation": M("cobblestone"), "carpet": M("blue_carpet")},
        decor=dict(
            floor=[D("candle", 2), D("flower_pot", 1), D("barrel", 1), D("lantern", 1)],
            edge=[D("barrel", 4), D("crafting_table", 1), D("bookshelf", 1), D("cartography_table", 1), D("spruce_log", 1)],
            ceiling=[D("lantern", 3, hanging=True)],
            yard=[D("barrel", 3), D("hay_block", 1), D("campfire", 2), D("lantern", 2), D("cobweb", 1), D("spruce_fence", 1)],
            centerpiece=[M("barrel"), M("barrel")],
            dais=[M("dark_oak_planks"), M("dark_oak_planks"), M("lantern")])),
    bosses=[dict(entity="minecraft:drowned", boss=dict(name="Capitán Corsario Ahogado", health=220, damage=12, armor=6, color="blue", xp=180,
        equipment={"mainhand": M("trident"), "head": M("iron_helmet")},
        abilities=[dict(type="slam", interval=120, radius=6, amount=8),
                   dict(type="pull", interval=200, radius=12),
                   dict(type="summon", entity="minecraft:drowned", count=3, threshold=0.5),
                   dict(type="aura", effect=M("mining_fatigue"), radius=8, amount=0)]))],
    guards=[("minecraft:drowned", 5, 8)],
    loot=[SHARD, ("minecraft:gold_ingot", 12, 2, 6), ("minecraft:emerald", 10, 2, 6), ("minecraft:iron_ingot", 12, 2, 6), ("minecraft:cod", 10, 3, 8),
          ("minecraft:nautilus_shell", 3, 1, 1), ("minecraft:heart_of_the_sea", 2, 1, 1), ("minecraft:enchanted_book", 3, 1, 1), ("minecraft:compass", 5, 1, 1)],
    boss_loot=[("arcana:arcane_shard", 20, 6, 10), ("minecraft:gold_block", 10, 2, 4), ("minecraft:heart_of_the_sea", 8, 1, 2),
               ("minecraft:trident", 6, 1, 1), ("minecraft:enchanted_golden_apple", 1, 1, 1), ("minecraft:diamond", 8, 2, 4)])

SITES["dwarven_deep_halls"] = dict(
    theme="Salones Enanos de las Profundidades", biome="#minecraft:is_mountain", step="underground_structures", spacing=(24, 10), tier=4,
    build=dict(archetype="crypt", depth=18, chests=6, density=70,
        palette={"wall": M("stone_bricks"), "wall_alt": M("polished_andesite"), "wall_crack": M("cracked_stone_bricks"),
                 "floor": M("polished_andesite"), "floor_alt": M("stone_bricks"), "pillar": M("chiseled_stone_bricks"),
                 "roof": M("stone_bricks"), "trim": M("cut_copper"), "light": M("glowstone"),
                 "window": M("glass"), "foundation": M("stone"), "carpet": M("red_carpet")},
        decor=dict(
            floor=[D("anvil", 1), D("iron_block", 1), D("coal_block", 2), D("gold_block", 1), D("raw_iron_block", 2), D("candle", 1)],
            edge=[D("barrel", 3), D("blast_furnace", 1), D("smithing_table", 1), D("iron_block", 1), D("raw_copper_block", 2), D("gold_block", 1)],
            ceiling=[D("lantern", 3, hanging=True), D("chain", 1)],
            tomb=[M("raw_gold_block"), M("raw_gold_block"), M("candle")],
            dais=[M("gold_block"), M("gold_block"), M("lantern")])),
    bosses=[dict(entity="minecraft:zombie", boss=dict(name="Rey Enano del Subsuelo", health=280, damage=13, armor=14, color="yellow", xp=240,
        equipment={"mainhand": M("diamond_pickaxe"), "head": M("diamond_helmet"), "chest": M("diamond_chestplate"), "legs": M("iron_leggings")},
        abilities=[dict(type="slam", interval=110, radius=6, amount=10),
                   dict(type="summon", entity="minecraft:silverfish", count=5, interval=260, radius=18),
                   dict(type="pull", interval=220, radius=14),
                   dict(type="aura", effect=M("mining_fatigue"), radius=10, amount=0)]))],
    guards=[("minecraft:zombie", 4, 6), ("minecraft:silverfish", 4, 6)],
    loot=[SHARD, ("minecraft:iron_ingot", 14, 3, 8), ("minecraft:gold_ingot", 12, 3, 7), ("minecraft:diamond", 6, 1, 3), ("minecraft:raw_iron", 10, 3, 8),
          ("minecraft:redstone", 10, 4, 10), ("minecraft:lapis_lazuli", 8, 4, 10), ("minecraft:iron_pickaxe", 3, 1, 1), ("minecraft:enchanted_book", 3, 1, 1)],
    boss_loot=[("arcana:arcane_shard", 20, 8, 12), ("minecraft:diamond", 14, 3, 6), ("minecraft:gold_block", 10, 2, 5),
               ("minecraft:netherite_scrap", 8, 1, 3), ("minecraft:enchanted_golden_apple", 1, 1, 1), ("minecraft:totem_of_undying", 2, 1, 1)])


SITES["pillager_warlord_keep"] = dict(
    theme="Fortín del Señor de la Guerra", biome="#minecraft:has_structure/pillager_outpost", step="surface_structures", spacing=(24, 8), tier=3,
    placement_extra={"exclusion_zone": {"chunk_count": 10, "other_set": "minecraft:villages"}},
    build=dict(archetype="courtyard", radius=13, ruin=0.1, chests=5, density=65,
        palette={"wall": M("cobblestone"), "wall_alt": M("dark_oak_planks"), "wall_crack": M("mossy_cobblestone"),
                 "floor": M("cobblestone"), "floor_alt": M("dark_oak_planks"), "pillar": M("dark_oak_log"),
                 "roof": M("dark_oak_planks"), "trim": M("stripped_dark_oak_log"), "light": M("shroomlight"),
                 "window": M("glass"), "foundation": M("cobblestone"), "carpet": M("red_carpet")},
        decor=dict(
            floor=[D("white_banner", 1), D("barrel", 2), D("hay_block", 1), D("cobweb", 1), D("candle", 1)],
            edge=[D("barrel", 3), D("crafting_table", 1), D("fletching_table", 2), D("dark_oak_fence", 2), D("hay_block", 2), D("white_banner", 1)],
            ceiling=[D("lantern", 3, hanging=True), D("chain", 1)],
            yard=[D("hay_block", 2), D("barrel", 2), D("campfire", 1), D("dark_oak_fence", 3), D("white_banner", 1), D("cobweb", 1), D("lantern", 1)],
            centerpiece=[M("dark_oak_log"), M("dark_oak_fence"), M("white_banner")],
            dais=[M("dark_oak_planks"), M("red_wool"), M("lantern")])),
    bosses=[dict(entity="minecraft:pillager", boss=dict(name="Señor de la Guerra Saqueador", health=260, damage=12, armor=10, color="red", xp=220,
        equipment={"mainhand": M("crossbow"), "head": M("iron_helmet"), "chest": M("iron_chestplate")},
        abilities=[dict(type="summon", entity="minecraft:vindicator", count=3, threshold=0.66),
                   dict(type="summon", entity="minecraft:ravager", count=1, threshold=0.33),
                   dict(type="slam", interval=140, radius=6, amount=8),
                   dict(type="pull", interval=220, radius=14)]))],
    guards=[("minecraft:pillager", 5, 8), ("minecraft:vindicator", 2, 3)],
    loot=[SHARD, ("minecraft:crossbow", 5, 1, 1), ("minecraft:arrow", 15, 8, 24), ("minecraft:emerald", 12, 2, 6), ("minecraft:iron_ingot", 12, 2, 6),
          ("minecraft:diamond", 3, 1, 2), ("minecraft:white_banner", 4, 1, 1), ("minecraft:enchanted_book", 3, 1, 1), ("minecraft:golden_apple", 2, 1, 1)],
    boss_loot=[("arcana:arcane_shard", 20, 6, 10), ("minecraft:emerald", 14, 6, 12), ("minecraft:diamond", 8, 2, 4),
               ("minecraft:crossbow", 4, 1, 1), ("minecraft:enchanted_golden_apple", 1, 1, 1), ("minecraft:totem_of_undying", 2, 1, 1)])

SITES["blackwood_manor"] = dict(
    theme="Mansión del Bosque Negro", biome="#minecraft:has_structure/woodland_mansion", step="surface_structures", spacing=(56, 16), tier=5,
    placement_extra={"spread_type": "triangular"},
    build=dict(archetype="hall", half_x=12, half_z=16, chests=6, density=70,
        palette={"wall": M("cobblestone"), "wall_alt": M("dark_oak_planks"), "wall_crack": M("mossy_cobblestone"),
                 "floor": M("dark_oak_planks"), "floor_alt": M("spruce_planks"), "pillar": M("dark_oak_log"),
                 "roof": M("dark_oak_planks"), "trim": M("stripped_dark_oak_log"), "light": M("shroomlight"),
                 "window": M("glass"), "foundation": M("cobblestone"), "carpet": M("red_carpet")},
        decor=dict(
            floor=[D("flower_pot", 2), D("candle", 2), D("cobweb", 2), D("skeleton_skull", 1), D("red_carpet", 2)],
            edge=[D("bookshelf", 4), D("chiseled_bookshelf", 2), D("barrel", 2), D("lectern", 1), D("cartography_table", 1), D("loom", 1), D("dark_oak_fence", 1)],
            ceiling=[D("lantern", 3, hanging=True), D("soul_lantern", 1, hanging=True), D("cobweb", 3)],
            dais=[M("red_terracotta"), M("red_terracotta"), M("lantern")])),
    bosses=[dict(entity="minecraft:vindicator", boss=dict(name="Barón del Bosque Negro", health=320, damage=15, armor=12, color="red", xp=320,
        equipment={"mainhand": M("iron_axe"), "head": M("iron_helmet"), "chest": M("diamond_chestplate")},
        abilities=[dict(type="summon", entity="minecraft:evoker", count=2, threshold=0.66),
                   dict(type="summon", entity="minecraft:vex", count=4, threshold=0.33),
                   dict(type="slam", interval=120, radius=7, amount=9),
                   dict(type="pull", interval=240, radius=14)]))],
    guards=[("minecraft:vindicator", 4, 6), ("minecraft:evoker", 2, 3)],
    loot=[SHARD, ("minecraft:emerald", 12, 3, 8), ("minecraft:diamond", 5, 1, 3), ("minecraft:iron_ingot", 12, 3, 8), ("minecraft:gold_ingot", 8, 2, 6),
          ("minecraft:book", 8, 1, 4), ("minecraft:enchanted_book", 4, 1, 1), ("minecraft:name_tag", 3, 1, 1), ("minecraft:golden_apple", 3, 1, 1),
          ("minecraft:totem_of_undying", 2, 1, 1)],
    boss_loot=[("arcana:arcane_shard", 20, 8, 12), ("minecraft:totem_of_undying", 10, 1, 2), ("minecraft:diamond", 12, 3, 6),
               ("minecraft:emerald_block", 4, 1, 2), ("minecraft:netherite_scrap", 4, 1, 2), ("minecraft:enchanted_golden_apple", 1, 1, 1)])

def build_json(s):
    b = s["build"]
    return {k: v for k, v in b.items()}

for sid, s in SITES.items():
    site = {
        "theme": s["theme"], "biome_tag": s["biome"].lstrip("#"), "tier": s["tier"],
        "bosses": [],
        "guards": [{"entity": e, "min": lo, "max": hi} for e, lo, hi in s["guards"]],
        "loot_table": f"arcana:sites/{sid}",
        "build": build_json(s),
    }
    for bs in s["bosses"]:
        boss = dict(bs["boss"])
        boss["loot_table"] = f"arcana:bosses/{sid}"
        boss["abilities"] = [{**a, **({"effect": a["effect"]} if "effect" in a else {}), **({"entity": a["entity"]} if "entity" in a else {})} for a in boss.get("abilities", [])]
        site["bosses"].append({"entity": bs["entity"], "count": 1, "boss": boss})
    w(f"arcana/sites/{sid}.json", site)
    w(f"worldgen/structure/{sid}.json", {"type": "arcana:site", "site": f"arcana:{sid}", "biomes": s["biome"], "step": s["step"],
                                          "terrain_adaptation": "none", "spawn_overrides": {}})
    sp, sep = s["spacing"]
    w(f"worldgen/structure_set/{sid}.json", {"structures": [{"structure": f"arcana:{sid}", "weight": 1}],
        "placement": {"type": "minecraft:random_spread", "spacing": sp, "separation": sep, "salt": 1000003 + 7919 * (list(SITES).index(sid) + 1), **s.get("placement_extra", {})}})
    w(f"loot_tables/sites/{sid}.json", loot_table("minecraft:chest", s["loot"], rolls=(4, 7)))
    w(f"loot_tables/bosses/{sid}.json", loot_table("minecraft:entity", s["boss_loot"], rolls=(3, 5)))

print(f"{len(SITES)} estructuras generadas")

# --- Estructuras vanilla que dejan de generarse (sustituidas por las nuestras con el mismo bioma) ---
# Se sobreescribe el structure_set vanilla con una lista vacía; los ficheros de structure vanilla siguen existiendo
# (tags de mapas, /place, etc.) pero ya no se generan solos.
VANILLA_REPLACED = {  # structure_set vanilla -> (spacing, separation, salt) originales de 1.20.1
    "desert_pyramids": (32, 8, 14357617),  # -> sunscorched_pharaoh_temple
    "igloos":          (32, 8, 14357618),  # -> frost_queen_citadel
    "jungle_temples":  (32, 8, 14357619),  # -> jungle_serpent_sanctum
    "swamp_huts":      (32, 8, 14357620),  # -> swamp_witch_hollow
    "pillager_outposts": (32, 8, 165745296),  # -> pillager_warlord_keep
    "woodland_mansions": (80, 20, 10387319),  # -> blackwood_manor
}
VANILLA_EXTRA = {  # campos extra de la colocación original, se conservan en el set vacío
    "pillager_outposts": {"exclusion_zone": {"chunk_count": 10, "other_set": "minecraft:villages"}, "frequency": 0.2,
                          "frequency_reduction_method": "legacy_type_1"},
    "woodland_mansions": {"spread_type": "triangular"},
}
for name, (sp, sep, salt) in VANILLA_REPLACED.items():
    w(f"../minecraft/worldgen/structure_set/{name}.json", {"structures": [],
        "placement": {"type": "minecraft:random_spread", "spacing": sp, "separation": sep, "salt": salt, **VANILLA_EXTRA.get(name, {})}})
print(f"{len(VANILLA_REPLACED)} structure_sets vanilla anulados")
