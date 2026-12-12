# Haven Performance Compat

Fixes between mods of the Haven server's modpack (Minecraft 1.21.1, NeoForge) that belong to none of the
mods themselves. Each fix switches itself off when the mods it is about are not installed, so the jar is safe in any
pack. Settings: Immersive Portal Rendering, Player Animation Data, Create Animation Distance, Create Effects Nearby; everything else needs no configuration. All fixes run in the game client except the Mekanism, schematic, portal crossing and card binder sort ones, which (also) run on the server: Mekanism, schematics, portal crossings, card binder sort, trains and elevators (spawn position), the delete key, spell aim, elevator riders and printed deployers.

| Fix | Mods | What it does |
|---|---|---|
| Portals with shaders on macOS | Immersive Portals (Aeronautics fork), Iris | Portals render through with shaders on, on a computer whose OpenGL has no `glCopyImageSubData` (OpenGL 4.3; macOS stops at 4.1). Without it the game aborts near a portal the moment shaders go on. |
| First look through a portal | Immersive Portals, Iris | The other dimensions' shader pipelines are built while the player joins, not at the first look through a portal (which cost about a second of shader linking and a full chunk rebuild: several seconds of jitter). The same for the extra pipelines Immersive Portals 2.8 uses when one frame shows a dimension more than once (your own dimension seen back through a far portal): the first two are built at the join, and a late one no longer makes the other dimensions build again (a 3 second freeze at a portal hub). |
| Portals no longer hold the frame for the GPU | Immersive Portals, Iris | Immersive Portals tests each portal in the camera's view cone (also one behind a wall) and waited for the GPU's answer in every frame. It now uses the answer of the last frame, and only when the GPU has it ready. Measured with Complementary Unbound on an RTX 4090 at 3840x1080 near three portals: 45 to 72 FPS in front of a portal, and the GPU went from 60 % to 98 % load. A portal that comes into view can show one to three frames late. Off: `"portals": {"exactVisibility": true}` in `config/haven-pack-defaults.json`. |
| No hitch at a portal crossing from JourneyMap | JourneyMap, Immersive Portals | JourneyMap saved and read back all its config files at every dimension change, on the render thread: about 110 ms at every portal crossing, with no loading screen to hide it. It now reads them once per server session. |
| Shader mipmaps made at join | Iris | The mipmaps a shader pack's passes need are made when a pipeline is built (behind the loading screen), not in the first frames a portal is in view (three frames of 109 to 136 ms). |
| Create parts cut at portals with Colorwheel | Colorwheel, Immersive Portals, Create, Sable | With Colorwheel (Create's instanced drawing under Iris shaders), Immersive Portals' cuts of Create's moving parts work again: parts behind a portal's far side no longer show in the portal view, and a Sable ship or a train carriage that is half through a portal no longer draws its shafts, cogs and wheels on the wrong side. |
| No stall when a portal comes into view with Colorwheel | Colorwheel, Iris, Immersive Portals | Colorwheel built its shader programs for a dimension or portal view the first time it drew there: seconds of freeze at the first look at a portal, worst after an update. The game now remembers which programs Colorwheel needs (`haven/colorwheel-programs.txt`) and builds them for all three dimensions while the player joins. The first join after an update is longer in exchange; the loading screen says "Compiling shaders..." and stays until that work is done. Its rewrite of the shader pack's sources is shared and done at the join too. |
| Colorwheel on macOS | Colorwheel, Iris, Immersive Portals | On a Mac, fluid in Create's glass pipes (and other see-through moving parts) was not drawn under shaders and chat said "Current shader pack contains broken shaders": Colorwheel kept texture slots in every shader program for things only some programs use (and for a transparency mode it turns off on a Mac), and the shader pack ran out of them. On a Mac each program now keeps only the slots it uses. Our portal cut and Flywheel's light buffers also raised an OpenGL error on every frame with a portal in view there, which filled the log with thousands of stack traces; they no longer do. |
| Shaders compiled at the game's start, not at the join | Iris, Immersive Portals, Colorwheel | With a shader pack on, every shader pipeline of the Overworld, the Nether and the End (and Immersive Portals' portal views of the first two) and every Colorwheel program is built when the title screen opens, behind a black "Compiling shaders... N%" screen with a bar (about 8 s on an RTX 4090 with a warm driver cache; it was 16 to 20 s behind the join's loading screen, with the character already in the world). A connection that is asked for sooner waits behind that screen. Iris no longer rebuilds everything at a join, and a join links no program; its screen says "Loading terrain... N%". Colorwheel's linked programs are kept on disk (`haven/program-binaries`) and are linked again only when a shader, its settings or the driver changed. |
| Trains and tracks stay visible near portals with shaders | Colorwheel, Immersive Portals, Create | Colorwheel culls Create's parts on the graphics card with state that assumes one camera a frame; Immersive Portals draws several views a frame, so a train's carriage and the tracks vanished and came back near portals. That culling of the main pass is off with Immersive Portals (frames with the carriage floor missing on one test ride: 127 to 157 before, 19 to 25 after, 19 with shaders off; same frame rate). `"colorwheel": {"gpuCulling": true}` in `config/haven-pack-defaults.json` turns it on again. |
| A train rider keeps the seat through a portal | Immersive Portals, Create | The server seats the player on the carriage's copy on the far side and a position packet of the same crossing took the player off it again on the client a few milliseconds later (NukaTeam's Gun Lib replaces the game's rider handler, so the list is watched on the packet). The player sat at the portal while the train went on. The client now seats the player again, and keeps a rider list it cannot use yet. |
| No "other side of the portal" message | Immersive Portals | The action bar no longer says "The other side of the Portal is not yet loaded" when you walk into a portal before its far side has loaded. You still wait at the portal until it has. |
| A smoother first trip through a portal | Immersive Portals, Iris, Colorwheel, JourneyMap, Sodium | The far side's chunk meshes are built while the player approaches (one extra terrain setup after some drawings of the portal's view, looking another way; nothing is drawn from it). Colorwheel's programs are saved after use, with the driver's finished code, and their uniform places are asked for at the start. JourneyMap keeps its minimap frame, theme textures and map image cache at a dimension change. A client resource that no pack has is remembered as missing. Animal Armor Trims builds its texture lists once. Long frames at a train's first crossing on the test ride: 1.3 to 1.8 s of freeze before, about four frames of 0.1 to 0.2 s after. |
| A train rider's view at the portal | Immersive Portals, Create | A rider's eyes pass the portal's plane a few frames before the server moves the rider across; the camera is held just in front of the plane for those frames, so the view is into the portal and not into the block behind it. |
| Shaders for other dimensions' portals | Immersive Portals, Iris, Colorwheel | A portal to a dimension the start did not cover (anything but Overworld and Nether, the End included) gets its pipelines, portal views and Colorwheel programs when it loads near the player, one step a frame, with "Loading portals..." on the action bar. Written, not tested in play yet. |
| Server list stays current | the pack's `config/haven-pack-defaults.json` | The pack's server entries in the player's server list get the pack's current address: a port spelled out, a new host name. Default Options copies the pack's list on a first launch only, so an address change never reached existing players. |
| No update popups from mods | Create Deep Seas | The mod's own "Deep Seas Update" screen, shown in front of the title screen whenever Modrinth has a newer build (alphas included), is off, and so is its request to Modrinth at start. The pack manages mod versions. |
| Mekanism blocks update again (server) | Mekanism, Immersive Portals | Mekanism's block updates (a fluid tank's level, a machine's state) reach the players again. Immersive Portals keeps its own chunk tracking, Mekanism asked the empty vanilla one, so it sent nothing: tanks looked empty although they held fluid. |
| Chemicals visible in tanks with shaders | Mekanism, Iris | With a shader pack on, the chemical inside a Dynamic Tank (and an Industrial Turbine, Boiler or Fission Reactor) is lit like a light source, so it shows in a dark room as it does without shaders. Mekanism draws multiblock contents at full sky light, which vanilla shows as full brightness anywhere; Complementary lights block entities from the real scene, so a pale gas (its alpha follows the fill level) in a roofed room was drawn but not visible. Fluids and the no-shaders look are unchanged. |
| No outdated resource pack warnings | vanilla | Resource packs made for another pack format (many work across versions but rarely bump the number) show and load like any other: no red "made for an older version" entry, no confirmation, and Minecraft no longer drops such a pack from the enabled list at start, including a pack the player once confirmed as outdated (vanilla kept it on in options.txt but never loaded it). Like the Fabric mod No Resource Pack Warnings, whose NeoForge port excludes 1.21.1. |
| Ctrl+Q drops a stack on macOS | vanilla | On a Mac, Control + the drop key (Q) drops the whole stack, as on Windows and Linux. Minecraft's whole-stack drop on macOS is Cmd+Q, which also quits the game. Cmd+Q stays as it was. The fix is not applied at all on Windows and Linux. With MacOS Input Fixes installed, its logging drops to warnings (it writes two lines per scroll step), its options get the pack's values once (`macosInputFixes` in `config/haven-pack-defaults.json`: Cmd for game shortcuts) and Ctrl+Q still drops the stack in its Cmd mode. |
| Portal exits on the right side (server) | Immersive Portals | When the server refuses a player's portal crossing because it still waits for the client to confirm an earlier position correction (frequent with a high ping), the player goes back in front of the portal, not into its plane. From the plane, a small step back went through the frame's reverse portal and out of the wrong side of the destination portal. |
| Pipes into portals keep their look | Immersive Portals (Aeronautics fork), Create, TFMG | A Create fluid pipe that opens onto a portal draws Immersive Portals' connection piece and its filler pieces up to the portal plane, not an open rim with a gap. TFMG replaces the pipe model's methods, so Immersive Portals' own model mixin cannot apply; Haven Performance Compat makes the same calls after TFMG's. Only with the original TFMG (1.2): TFMG Community Edition leaves Create's pipe model alone, and Immersive Portals' own fix works again. |
| No NTGL error on join | NTGL (NukaTeam's Gun Lib) | Joining a server no longer logs a NullPointerException from NTGL: the projectile list the server sends is skipped on a client where NTGL never made the manager that would hold it (NTGL does not read that list on the client). |
| Block settings in Create schematics | Create; AE2, ExtendedAE, Pipez, Mekanism, Refined Storage, Storage Drawers, Trash Cans, Simple Magnets | Create copies no data of other mods' blocks into a print, so they printed with factory settings, and AE2 cables broke at once with a glass sound ([Create issue 5966](https://github.com/Creators-of-Create/Create/issues/5966)). Now a Schematicannon or creative print keeps each block's settings: AE2 parts and facades on their sides, bus and interface filters, modes, priorities, level emitter amounts, upgrade cards; Pipez extracting and cut sides and upgrades with their filters; Mekanism transmitter connections, machine side setup, ejector, redstone control, machine settings (sorter and miner filters) and upgrades; Refined Storage configuration (what its configuration card copies) and upgrades; Storage Drawers locks, shroud, priority, framing, upgrades and remote links; Trash Cans filters; coil ranges and filters. Never copied: stored contents, patterns, owners, frequencies and P2P links. The Schematicannon charges every upgrade and part it places (an upgrade with no recipe, such as a creative one, is left out). Links between blocks (filter destinations, remote drawer links) follow the print, and a rotated or mirrored schematic turns parts, side settings and blocks (AE2, Refined Storage, Pipez, coils). The Schematic and Quill's "save to file" asks the server for these settings, which the client does not have. |
| Trash slot always visible | TrashSlot | The trash slot shows on every screen with your inventory and sits under the bottom-right corner of your hotbar panel (TrashSlot put it under the corner of the screen's box, which floats away on many mod screens). Screens without your inventory (Train Schedule, Waystones, Elevator) show none. The toggle key does nothing. A slot you dragged stays where you put it; the pack can set a spot per screen (`trashSlot.positions` in `config/haven-pack-defaults.json`). |
| Printed deployers have an owner (server) | Create, Create Encased; a claim mod such as FTB Chunks | A Deployer (also a cased one: brass, copper and the other Create Encased deployers) printed by a Schematicannon belongs to the player who pressed Play on that cannon, as a hand-placed one belongs to its placer. Before, a printed deployer had no owner ([Create issue 6219](https://github.com/Creators-of-Create/Create/issues/6219)), so a claim mod that allows a fake player only for its owner refused all it did inside a claim (it held a sapling and never planted it). Deployers printed before this fix stay without an owner: break and place them again. Other printed blocks that take an owner when placed get the print's starter too (Mekanism security, SecurityCraft and others): the cannon places each block for a stand-in of that player. Waystones, MineColonies, Create Furnitures and Create Stuff 'N Additions blocks stay as Create places them; AE2 gives such a stand-in no owner. |
| Delete key empties stack-upgraded slots (server) | TrashSlot, Sophisticated Backpacks/Storage | TrashSlot's delete key on a slot holding more than one stack (a stack upgrade's 256 or 4000) deletes the whole slot at once. TrashSlot picked the slot up and trashed it only when the cursor held all of it, so such a slot left one stack on the cursor. The trash slot keeps the last stack (what undo gives back). |
| Right-click drag fills a held backpack | Mouse Tweaks, Sophisticated Backpacks | With a backpack on the cursor, a right-button drag over slots puts each stack it passes into the backpack, in chests and the inventory, as Mouse Tweaks does for bundles. Empty slots are skipped, so the backpack is never put down. |
| Backpack settings show the contents at once | Sophisticated Backpacks/Storage (Sophisticated Core) | The settings screen of a backpack with a stack upgrade shows the bag's contents on the first open. Sophisticated Core sends them, but its client code dropped that packet for the settings screen, so the screen could show an empty or old bag until Back and Settings again. |
| Backpacks on contraptions keep their colours | Create, Sophisticated Backpacks Create Integration | A dyed backpack on a moving contraption draws in its colours, not white. The integration empties the backpack's block data on the contraption, and the moving block got a placeholder with no colours. |
| Spell book clicks hit the mob you clicked (also on the server) | Ars Nouveau | A Touch spell right-clicked onto a mob (a familiar with the Name spell) hits that mob on a server. Ars aimed again on the server, where a small moving mob is a little ahead of what the player sees, so most clicks hit the floor. The client now names the mob under its crosshair and the server uses it while it is within reach. |
| Spell casters cast on a mob you click | Ars Nouveau | A right-click on a mob with a spell book, wand or other caster casts the spell, also within reach. Before, familiars (Wixie, Bookwyrm, Drygmy, Amethyst Golem), villagers and pets took the click and no spell was cast unless the player stood out of reach. Sneak + click keeps the mob's own interaction. |
| Elevator riders stand (server) | Create, Fresh Animations' player pack | Other players see someone riding a moving Create elevator (or any contraption) standing, not falling or jumping, also with lag. The server's "in the air" state for a rider on a moving floor now stays as Create leaves it; only what other players are sent changes, so a ride costs no extra hunger (0.30.7 to 0.31.0 charged a jump on most ticks of a ride up). |
| Key binding moves | the pack's `config/haven-pack-defaults.json` | When a mod update puts a key on one that another mod uses, the pack's `keys` rules move it once, from the old default to a free key, and only while the player still has the old default. A key the player bound themselves stays. The move works on the first launch. |
| Jade below the macOS notch | Jade, the pack's `config/haven-pack-defaults.json` | On a Mac, Jade's "what am I looking at" box moves down from the top edge (the pack's `jade.macos` value) so a MacBook's camera notch does not hide it, unless the player moved the box themselves. |
| Card binder search and sort (also on the server) | Easy Mob Farm | The Mob Capture Card binder gets a search box (card name or mob id) and a sort (Name A-Z, Name Z-A, Rarity), remembered on this computer. The sort moves the real cards on the server, so the order stays everywhere; a click waits for the sort's reply (one round trip), so it never lands on a moved card. While typing, E and Q go to the search box. A server without this mod leaves the cards in their order (search still works). |
| Tooltips always on top | vanilla | A tooltip covers whatever is under it. Some screens draw items or panels deeper than Minecraft's tooltip depth, so they showed through it (Create's Ponder item index, among others). Right before a tooltip draws, what is queued is drawn and the depth buffer cleared, so every tooltip (vanilla, JEI, Ponder, Legendary Tooltips) is on top. |
| Sign editor rows apart | Big Sign Writer, Unlocked Typing | Both mods put a row of buttons right above the sign screen's Done button. With both installed, Unlocked Typing's row moves up one row, and Big Sign Writer's open font list no longer shows Done through it. |
| Immersive Portal Rendering setting | Immersive Portals | Mods > Haven Performance Compat > Config, under Experimental Optimizations: Fast (the default: the view through a portal, but a portal seen through another portal shows a purple plane), Normal (the full view through portals, portals inside portals included) or Disabled (a purple plane, no world rendered behind it; teleporting still works). With Disabled, the portal view pipelines are not built at the game's start either, which saves their video memory. Fast matters where several portals are close together: each portal inside a portal view is one more full frame of the shader pack. On a test copy of a base with a three-portal Nether hub (RTX 4090, 3840x1080, Complementary Unbound) the view into a portal went from 95 FPS on Normal to about 148 on Fast. Disabled raised FPS from about 25 to 41 in the overworld and 29 to 53 in the Nether on an M1 Pro, and 183 to 278 and 181 to 388 on an RTX 4090. Saved on this computer. |
| Copper Chests in Sophisticated Storage (also on the server) | Sophisticated Storage, Haven Backports | A tier upgrade used on a placed Copper Chest (Haven Backports, Mojang's from newer Minecraft) gives the Sophisticated chest of that tier with the copper look, its stage, its wax and its items; a double chest converts whole. The chest keeps aging as Mojang's copper does, honeycomb waxes it, an axe takes the wax off and then scrapes a stage, and both halves of a double chest change together. The names are Sophisticated Storage's look + tier form: "Exposed Copper Iron Chest", "Copper Copper Chest". Barrels have no copper look (Mojang has no copper barrel). Craftable too: a Copper Chest of any stage and a lever give the basic Sophisticated chest of that look (the shape of Sophisticated Storage's own vanilla chest recipe), its tier recipes keep the look, and the looks are listed with its chests in the creative tab and JEI. |
| Paxels scrape Create copper (also on the server) | Create: Oxidation | Tools that do an axe's work without being an axe (Mekanism paxels, other multi-tools) scrape aged Create copper blocks and take their wax off, as they already do on vanilla copper. Create: Oxidation accepted only real axes. |
| Mega Torch areas on the map (also on the server) | Torchmaster, JourneyMap | A toggle under the add-on buttons of JourneyMap's fullscreen map (off by default, remembered on this computer) outlines the areas of the Mega Torches you know: the ones whose area you have stood in. Overlapping areas merge into one outline. Torches you have never been near stay off your map, so other players' bases are not shown. |
| Saving a waypoint no longer crashes | JourneyMap | A waypoint whose icon is another mod's texture that no longer exists (renamed or removed by an update) crashed the game in the waypoint manager after every save, and in the waypoint editor. Such an icon is now drawn as JourneyMap's own waypoint icon, and `latest.log` names it once (`[waypoint icons]`). Same in JourneyMap 6.0.2 to 6.0.10. |
| No memory leak at a rejoin | Immersive Portals, Create, NTGL | Leaving a world kept the old session in memory: the Nether and End levels a portal had shown (Immersive Portals drops them without the unload event, so Create's Redstone Link networks kept them) and the old player (NTGL's held-item map never let go of a player). They are now released; after a rejoin only the current session's levels are left. |
| HUD and chat stay in place | any mod | If a mod leaves the HUD's drawing position moved (a draw that fails part-way, a "before" without its "after"), every later HUD part and the open screen were drawn shifted: chat ended up on JourneyMap's minimap or off the screen. Each HUD layer and the screen are now drawn from the frame's own start; the first time it happens, `latest.log` names the layer it happened after (`[hud position]`). |
| Schematicannon prints machine parts and engine shafts | Create, Create Ore Excavation | A printed Drilling Machine or Fluid Extractor came out as its core block only, and steam engines without their shafts: those blocks have no item, so the Schematicannon skipped them. Ore Excavation's machine parts now print for free (the machine's own item is still charged) and an engine's shaft prints for a shaft. Parts that fall away during a print (a part stands only on another part, and blocks land out of order) are put back when the print ends. |
| Schematicannon prints mob farms at their tier | Create, Easy Mob Farm | A tier 2 or tier 3 farm in a schematic printed as the lowest tier: Easy Mob Farm takes a placed farm's tier from the item, and the cannon used a plain one. The print now needs a farm item of the saved tier and places that tier. |
| Repository Upgrade (also on the server) | Sophisticated Storage, Ars Nouveau | A new Sophisticated Storage upgrade. A chest, barrel, limited barrel or shulker box with it works as an Ars Nouveau Repository: place it so it touches a Repository Catalog, a Repository or another storage with the upgrade, and the Catalog, Wixies, Starbuncles and the Storage Lectern use it. Item frames and scrolls on it filter as on a Repository; stack upgrades count. A double chest is one repository. Recipe: 4 gold nuggets (corners), 4 archwood logs (sides), 1 Upgrade Base (centre). Not for backpacks. |
| Pale oak and poplar train tracks (also on the server) | Steam 'n' Rails, Haven Backports | Train tracks with pale oak and poplar ties, in standard, wide and narrow gauge, as Steam 'n' Rails has for the other woods. Made the same way: sequenced assembly from the wood's slab (standard and narrow), or from the standard track (wide). |
| Trains and elevators visible (server) | Create | A train that comes into view no longer stays invisible at the edge of view until it leaves and comes back ([Create issue 10660](https://github.com/Creators-of-Create/Create/issues/10660)), and an elevator (or another pulley, piston or bearing contraption) no longer vanishes for one player while others still see it. The server now spawns each on the client at its real position. Players need nothing new: the server alone fixes it. |
| Elevator keeps its called floor (server) | Create | An elevator no longer drives to height 0 and ignores its button after a server restart. Create could lose the saved floor of an elevator whose chunk was loaded but not active, and then save "0" as the floor. The saved floor is now kept, never invented, and an elevator already holding that 0 goes back to the floor it was last called to. |
| Turned schematics keep working (server) | Create, Create Ore Excavation | A schematic placed turned or mirrored now comes out working: fluid tank and item vault groups join as one (they came out in pieces), a Rotation Speed Controller keeps its direction relative to the rest of the machine (belts and machines behind it ran backwards), and a Drilling Machine keeps all its parts (most fell away and it reported a speed problem). |
| Vein overlay switches off | Create Ore Excavation, JourneyMap | The full map's "veins overlay" switch removes every vein box and label. Before, boxes drawn before a dimension change (every portal crossing) stayed on the map with the switch off. |
| Create Animation Distance (setting) | Create, Flywheel, Create Crafts & Additions | Create machines farther than this many blocks (default 30, Haven Performance Compat settings screen: 8 to 128 or Unlimited) stop their moving parts (steam engine pistons, deployers, arms, presses, mixers and others pause in their last pose), steam jets, burner flames and smoke and boiler sounds; shafts and cogs keep turning, and closer machines are unchanged. A second setting, Create Effects Nearby (default nearest 10), lets only the nearest steam engines and blaze burners show steam, flames and smoke and make their sounds. A running steam plant of 54 engines and 55 burners played about 110 sounds a second, each traced by Sound Physics Remastered even where nobody hears it. Measured at a shop 40 blocks from that plant: client tick 6.5 to 4.3 ms, 1 % low 48 to 72 FPS. |

## Download

**[Latest build](https://github.com/Frosthaven/minecraft-haven-compat/releases/latest)**: drop `haven-compat.jar` into
`mods/` in the client instance, and on the server for the Mekanism fix. The Haven pack delivers it to both by itself
(`mods/haven-compat.pw.toml`, side both).

## The portal fix

Immersive Portals renders see-through portals in two ways: with stencil tricks on the main framebuffer when no shader
pack is active, and through its own portal framebuffers when Iris shaders are on. The shader path has two bugs that only
show on a strict driver without OpenGL 4.3, which today means every Mac:

1. Its normal shader renderer copies depth from the main framebuffer into the portal buffers with a blit, after turning
   the main framebuffer's stencil off. The portal buffers are packed depth+stencil; a plain depth buffer on Apple's
   driver is 32-bit float. The OpenGL spec makes a depth blit between different formats an error. PC drivers let it
   pass; Apple's reports `GL_INVALID_OPERATION`, and Immersive Portals answers by switching itself to its
   "compatibility" renderer.
2. The compatibility renderer copies depth and color with `glCopyImageSubData`, an OpenGL 4.3 function, with no
   capability check. On a driver without it LWJGL aborts the whole JVM ("No context is current or a function that is
   not available in the current context was called").

Haven Performance Compat fixes both, and only where `glCopyImageSubData` is missing, so a computer with OpenGL 4.3 runs
Immersive Portals exactly as before:

- the main framebuffer keeps its stencil in the shader path, so Immersive Portals' own framebuffer hook gives it the
  same packed format as the portal buffers; the depth blit is legal, the normal renderer stays in use, and
  portal-in-portal views keep working;
- the two `glCopyImageSubData` copies become blits, so the compatibility renderer can never abort the game either;
- should Immersive Portals change the classes these patches name, the mod falls back to holding its render mode at
  `none` while shaders are on (portals still teleport, they show as empty frames) and tells the player once in chat.

Why this matters beyond one Mac: the pack's players are on Windows, Linux and macOS with very different OpenGL
drivers. A spec-legal depth copy and a capability check are what make the same jar behave the same on all of them;
lenient drivers hiding a spec violation on one platform is what turned a working feature into a crash on another. The
real fix belongs upstream (Immersive Portals: Aeronautics); this mod carries it until then.

`latest.log` tells what happened under `haven_compat`: `[portal depth]` lines for the capability check, the stencil
hold and each blit; `[portal guard]` lines for the fallback. `-Dhaven_compat.assumeNoCopyImage=true` runs the fallback
path on a computer that has the function, for testing.

## The portal first-look jitter

Iris builds one shader pipeline per dimension, on first use. With Immersive Portals that first use was the first frame a
portal into that dimension was in view: seconds of shader linking on the render thread (4 s for the Nether and 6 s for
the End with Complementary on an M1 Pro), then a full chunk rebuild. Once per dimension per session. This mod hooks the
moment Iris builds the pipeline of the dimension the player is in and builds the other two right there, then leaves the
player's active (a lookup, no rebuild). With Immersive Portals that moment is the rebuild after its switch to the Iris
renderer on the first world frame, behind the "Loading terrain" screen: the join takes those seconds longer, play does
not hitch. A shader pack reload builds them again the same way. `[iris prewarm]` lines in `latest.log` give each build's
time. Off without Iris or a shader pack; off by choice with `"portals": {"prewarmPipelines": false}` in
`config/haven-pack-defaults.json`.

Immersive Portals 2.8 adds up to three more pipelines per dimension, for the second and later views of that
dimension in one frame, and builds each on first look. The prewarm builds them for the dimensions a portal links (the
Overworld and the Nether at the start; `"portals": {"prewarmPortalViews": 3}` views each, 0 turns that off).

Since 0.37.0 this work runs when the title screen opens, one step a frame (`portals/WarmQueue`), behind
`portals/CompileScreen`. Immersive Portals' switch to its Iris renderer is asked for there, the pipelines are kept
through the join, and Colorwheel's draw managers (the holders of its programs) are built ahead per dimension and given
to the engines when a level appears. When the start's round did not run or did not finish, the join's round does the
rest behind its loading screen, as before. `[iris prewarm]`, `[colorwheel warm]` and `[program cache]` lines in
`latest.log` say what was built where.

## The server list fix

The pack declares its servers in `config/haven-pack-defaults.json`:

```json
{"servers": [{"name": "Haven", "address": "minecraft.thedragon.dev:9205", "previous": ["minecraft.thedragon.dev"]}]}
```

On the first client tick of a session, every entry of the player's list that is that server gets the current
address: an entry whose address is the current or a previous one, or that carries the pack's entry name. A server with
no entry is added at the top; an entry that became a duplicate goes. Other entries, the names and the order stay the
player's. To move the server to a new host or port, change `address` and put the old one into `previous`; the players'
entries follow on their next launch. No file or no `servers` key: nothing happens. `latest.log`: `[servers]` lines.

## Update popups

A mod that checks for its own updates nags a modpack player about something they cannot do (the pack pins the version)
and, as with Create Deep Seas' alpha 3.4.1 shown to everyone on 3.3.0, about builds the pack would not take. Haven Performance Compat
cancels such a check at its start, one mixin per mod, applied only when that mod is installed. `latest.log`:
`[update nags]` lines.

## Jade below the notch

A full screen game on a MacBook with a camera notch draws under the notch, and Jade's box sits at the top centre, behind
it. Jade keeps the position per player in `config/jade/jade.json` (`overlay.overlayPosY`, 1.0 = top edge), which the pack
ships. The pack declares in `config/haven-pack-defaults.json`:

```json
{"jade": {"packValue": 1.0, "macos": 0.94, "force": false}}
```

On macOS, on the first client tick, the box moves to `macos` while it still stands at `packValue`; a box the player moved
stays (`force: true` moves it every launch). Other systems: nothing. `-Dhaven_compat.assumeMac=true` runs the macOS path
elsewhere, for testing. `latest.log`: `[jade notch]` lines.

## Pack defaults

The pack's one-time defaults, moved here from Haven Create UI Remix (an optional mod; this one is required). While the
game starts, right after Minecraft reads the selected resource packs and before it loads them: the resource packs listed
in `config/haven-pack-defaults.json` (`resourcePacks`) are enabled once, in order; order fixes (`resourcePackOrder`: `id`
right above `above`) move a pack once, when both are on, and the player's later order stays; `darkLoadingScreen: true`
switches the Monochrome Logo option on once, so NeoForge's early loading window (it reads `darkMojangStudiosBackground`
from options.txt) and Mojang's loading screen are black, not red, from the next launch. Only those lines of options.txt
change (0.11.0 to 0.17.0 saved the whole file at that point, before mods add their key bindings, and every mod key
binding went back to its default). Done there, a pack change costs
no extra resource reload (up to 0.10.0 these ran on the title screen, and Minecraft reloaded every resource behind a
third progress bar). On the first title screen of a session, the first run sets Iris's shader pack per OS (`shader`). At mod construction, before Iris loads its
pack, per-OS shader pack options (`shaderOptions`) are written into `shaderpacks/<pack>.txt`: a key the file lacks, or
one that still holds the value written before, gets the pack's value; a value the player changed stays. First use:
Apple's OpenGL stops at 16 texture units, and with Create Deep Seas 3.4's hull sampler Complementary at Block Reflection
Quality High overflows (Iris: "No more available texture units", shaders off), so macOS runs it at Low. State in
`config/haven-pack-defaults.state.json`, the same file and keys as before, so existing installs apply nothing again.

## Mekanism block updates

Mekanism sends a block's update packet (`PacketUpdateTile`: a fluid tank's fill level, machine states) only when
`PacketUtils.hasPlayersTracking` finds a player whose vanilla chunk tracking view holds the chunk
(`ChunkMap.isChunkTracked`). Immersive Portals cancels vanilla's `applyChunkTrackingView` and tracks chunks itself, so
every view stays empty and Mekanism sent nothing. The client kept the tank's fluid from the chunk data but its fill
level at zero, and Mekanism draws no fluid at level zero. Haven Performance Compat answers that check from `ChunkMap.getPlayers`,
which Immersive Portals overwrites with its own tracking and which NeoForge sends the packet through. Server side, only
when both mods are installed; in single player the built-in server takes it from the client's copy.

## Refused portal crossings

The client teleports itself when its eye crosses a portal, then sends the crossing to the server. Immersive Portals'
`ServerTeleportationManager.onPlayerTeleportedInClient` refuses it while the server waits for the client to confirm a
position correction (`has awaiting teleport`) and puts the player at the server's position. That position is the
client's last move, 1 to 3 cm behind the portal plane. Each frame holds two portals, one for each side, so the player
now stands in front of the reverse one, and a small step back takes it: the player arrives on the other side of the
destination portal. Haven Performance Compat wraps that call: for this reason only, in the same dimension, the player moves along the
portal's normal until the eye is 10 cm in front of the plane, when no block is in the way.
Server side, only with Immersive Portals installed.

## Trains and elevators visible

The server starts sending an entity once the chunk it is in now is in the player's view, but the vanilla spawn packet
carries the last position it sent (`ServerEntity.getPositionBase()`), which a Create carriage updates only every third
tick. A carriage that already existed on the server (the player's render distance below the server's simulation
distance, or another player near the train) and had just crossed into the player's outermost chunk spawned up to two
ticks of travel behind, in a chunk the client never received. The client ticks no entity in a chunk it does not hold,
a carriage moves and becomes renderable only in its own client tick, and the client skips server move packets for
carriages, so it stayed frozen out there: the train looked invisible at the station. Haven Performance Compat sends the carriage's
real position in its spawn packet. Server side, only with Create installed; clients with an older Haven Performance Compat get the
fix too.

Elevators, and other contraptions a pulley, piston or bearing moves, have the same stale spawn position (the server
refreshes theirs every 40 ticks). Their spawn data also gives the pulley's position as an offset from the elevator's
position on the server now; the client adds it to the stale spawn position, finds no pulley there and deletes the
elevator, for that player only, until they leave its range or join again. The real spawn position fixes both.

## Development

`./gradlew build` (Gradle on JDK 17 or 21, mod on Java 21). Other mods are reached by class name only (mixin targets,
reflection), never on the compile classpath. Every push to `main` publishes a rolling `latest` release and an immutable
`v<version>-<commit>` release, which the Haven pack pins by hash (`just bump-mod haven-compat` in minecraft-haven-pack).
