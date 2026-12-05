NUCLEAR MOD for Minecraft Forge 1.20.1 (Java 17)

BUILD: upload this folder to GitHub (the .github/workflows/build.yml builds the jar automatically,
download "nuclearmod-jar" from the Actions tab), or run ./gradlew build with the MDK wrapper.

BOMBS (all explode by redstone or flint & steel, 6 s fuse):
 - Tactical charge (iron ingots + TNT + diamond): radius 16
 - Nuclear bomb (iron blocks + TNT + nether star): radius 36
 - Tsar Bomba (netherite + nether stars + a nuclear bomb): radius 70
 - Command (op): /nuke  /nuke small  /nuke tsar

AFTER THE BLAST: shockwave breaks glass/doors/leaves far away, white flash + ringing, mushroom cloud,
radioactive soil, a radiation zone and a drifting radioactive cloud (a roof or a bunker protects you).
Everything fades in about 20 game days (config/nuclearmod-common.toml).

YUKI (spawn egg in the creative tab): feed her a cookie / cake / sweet berries to befriend,
right-click = sit/stand, sneak + right-click = hug, music disc = dance, dye (pink/light blue/white/brown) = hair color,
Anti-Rad Pills heal her. She warns you about radiation and gives gifts.

RIN (second companion, spawn egg): a scientist in a lab coat with glasses. Same interactions as Yuki
(treats, hug, music disc dance, sit) plus: she automatically cures your Radiation effect when you are near
(cooldown 1 min), and often gifts Anti-Rad Pills. Dyes: black / cyan / yellow change her hair.

AI (OpenAI-compatible API, your own key)
 1. Start the game once, then edit config/nuclearmod-common.toml, section [ai]:
    enabled=true, endpoint=<your provider's chat completions URL>, apiKey="...", model="...".
 2. Chat with Yuki: write "Юки, <message>" in chat (she must be tamed and within 48 blocks).
    She answers in character and can act: sit, stand, come, dance, wave, hug, gift, hearts, attack.
 3. Builds: "Юки, построй средневековый замок с башнями" or "/aibuild <description>".
    Creative players / operators only (config). Undo: "Юки, отмени постройку".
