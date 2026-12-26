<p align="center">
  <img src=".github/logo.png" width="180" alt="SIMBAproduz">
</p>

<h1 align="center">SMB GORE</h1>

<p align="center">
  Zombies react to where and how you hit them in Project Zomboid Build 42: cuts, wounds, blood and falls.
</p>

<p align="center">
  <img alt="Version" src="https://img.shields.io/badge/version-0.4.0-ff1b8d">
  <img alt="Game" src="https://img.shields.io/badge/Project%20Zomboid-42.22.2%20%7C%2042.23-3a3a3a">
  <img alt="Requires" src="https://img.shields.io/badge/requires-ZombieBuddy%202.3.4%2B-6a5acd">
  <img alt="License" src="https://img.shields.io/badge/license-GPL--3.0-2fb4ff">
  <a href="https://steamcommunity.com/sharedfiles/filedetails/?id=3845568832"><img alt="Steam Workshop" src="https://img.shields.io/badge/Steam%20Workshop-3845568832-1b2838"></a>
</p>

---

## What it does

Where you hit, the weapon and the side the blow comes from decide the wound, the piece that comes off and the way the
zombie falls.

- **Falls.** Each hit picks a fall by weapon, spot, side and what the zombie was doing. The body stays on the ground in
  the pose it landed in. Almost all of the 9,000+ fall animations were simulated outside the game on a weighted
  skeleton with muscles at each joint, then turned into animation.
- **Cuts.** Axes, swords and katanas cut where they land and the hits add up on the same bone until the limb comes
  off. A shotgun up close can tear a limb off in one shot. A blow to the waist can split the zombie in half. The piece
  that comes off flies, lands and stays, with that zombie's skin, clothes and wounds, and you can pick it up.
- **Corpses.** With an axe or a long blade you can keep cutting a corpse on the ground. The piece is the limb you cut,
  the corpse shows everything it lost, the same limb can be cut again higher up, and the head can come off in two cuts.
- **Wounds and stomps.** Blades cut, bullets pierce, blunt hits bruise. Stomping a downed zombie's head opens it in
  stages.
- **Blood.** Sprays with each hit, stays on floors, stairs and furniture, is saved with the world, and in multiplayer
  everyone sees the same.
- **SMB GORE 3D** (`SMB_GORE3D`, in the same Workshop item) is an optional layer for the third-party
  [Viewpoint](https://steamcommunity.com/sharedfiles/filedetails/?id=3809306528) 3D camera: it draws the GORE cuts,
  wounds and blood in the 3D view.

Every part can be turned on and off in **Sandbox > SMB GORE**. It does not change zombie health or how many hits a
zombie takes. Other gore, blood or ragdoll mods change the same things and do not go well with it.

## Install

1. Install **[ZombieBuddy](https://steamcommunity.com/sharedfiles/filedetails/?id=3619862853)** and follow its
   [installation guide](https://github.com/zed-0xff/ZombieBuddy/blob/main/doc/Installation.md). ZombieBuddy is the
   open Java mod loader this mod runs on.
2. Subscribe to **[SMB GORE](https://steamcommunity.com/sharedfiles/filedetails/?id=3845568832)** and enable
   `SMB_GORE` in **MODS on the main menu**, and in your server's mod list if you run one. For the 3D layer, also
   enable `SMB_GORE3D` (and Viewpoint).
3. Start the game. Before it loads each jar for the first time, and again after every update, ZombieBuddy opens a
   window with the file's SHA-256. It should match the hashes in [Verify it yourself](#verify-it-yourself). Click
   **Yes** to allow it, then restart the game.

If the Java part did not load or stops, SMB GORE turns itself off and says so on screen; zombies then fall and bleed
like in the base game.

**Multiplayer.** The server decides every cut and every death, so SMB GORE runs on the server too:

- **Dedicated server:** install ZombieBuddy on the server as well (on Linux it is a `-javaagent` launch option, see its
  guide) and add `ZombieBuddy` and `SMB_GORE` to the mod list. Every player needs the same mods.
- **Host button:** the game starts the Host server without ZombieBuddy. SMB GORE adds the ZombieBuddy you already use
  to that server, with only the SMB approvals you already made; Java mods by other authors do not run there. If it
  cannot do that safely, the server starts the way it always did, the game shows a short message and zombies fall and
  bleed like in the base game.
- `SMB_GORE3D` runs only on the player's PC (`media/java/client/`). Turn it on in the main menu before joining.

## How the Java part works

> **Java mods are not sandboxed.** A Java mod runs with the same access as the game itself. Read
> [A Note on Java Mods and Modding](https://projectzomboid.com/blog/news/2026/10/a-note-on-java-mods-and-modding/)
> from The Indie Stone before you install any Java mod, this one included. The full source is in this repository and
> you can rebuild both jars yourself.

SMB GORE uses only what ZombieBuddy offers to every Java mod:

- **`Main`** (`com.simbaproduz.gore.Main`): ZombieBuddy calls it once when the game starts. It loads the game classes
  the mod changes and checks that every method and field it needs exists.
- **`@Patch`**: 132 small classes named `GorePatch*` (one file each). ZombieBuddy adds them at the start or end of
  131 methods in 58 game classes. The full list is below.
- **`@LuaMethod`**: functions the mod's Lua calls to turn the Java part on, read its state and pass Sandbox settings.

What it touches outside the game's memory:

- **No network code of its own.** In multiplayer it uses the game's own messages: the server sends cut and death
  events to nearby players as game server commands, and adds its data to the game's own zombie packets. When hitting a
  corpse gets blood on you, your game sends your new look with the game's own appearance packets.
- **Reads** its data tables from the mod's own `media` folder, through the game's file system, and its own jar (to
  list its `GorePatch` classes). When Viewpoint is loaded, it also reads the bytes of 26 Viewpoint classes through
  Viewpoint's own class loader and compares their SHA-256 with the list in the source, to confirm it is a Viewpoint
  the mod was checked with. If one differs, SMB GORE draws no cuts in that session and shows a window saying so.
- **The Java part writes no files.** The blood on the ground is saved inside your save by the game's own save and load
  code.
- **Changes a few of the game's internal values directly.** Some things the mod needs are not reachable through the
  game's normal functions, so it uses Java reflection to read them, to change a few of them and to call a few internal
  game functions. What it changes in the game: the corpse picture of `IsoDeadBody` (`atlasTex`), the fall timer of
  `IsoFallingClothing` (`dropTimer`), and on a severed body piece the `fakeDead` and `reanimateTime` of
  `IsoDeadBody`, so a piece never gets up as a zombie, and the `holes` of its `HumanVisual`, so the skin of the piece
  comes out clean. When the game rebuilds a character's texture, SMB GORE gives the old one back to the game's own
  texture stock (`TextureCombiner`) so it does not stay on your graphics card; with Viewpoint loaded it does not do
  this. With SMB GORE 3D on, it also adds its blood to Viewpoint's
  blood list (`count` of that list). It only touches objects in memory, nothing on your disk, and each place is in
  the source.

The mod checks itself. About 600 frames after it turns on, it confirms that its patches actually ran. If one did not
(for example, another mod replaced the same game method), SMB GORE turns itself off and shows the reason on screen
instead of failing silently. On a server it confirms only the death and corpse patches, because a dedicated server does
not run the drawing code.

<details>
<summary><b>Game methods changed by SMB GORE</b> (131 methods in 58 classes)</summary>

| Game class | Methods |
|---|---|
| `gnu.trove.map.hash.TShortObjectHashMap` | `put` |
| `zombie.CombatManager` | `applyBlood`, `attackCollisionCheck` |
| `zombie.FliesSound` | `corpseAdded`, `corpseRemoved` |
| `zombie.Lua.LuaEventManager` | `triggerEvent` |
| `zombie.VirtualZombieManager` | `createRealZombieAlways`, `removeZombieFromWorld` |
| `zombie.ai.states.ZombieHitReactionState` | `animEvent` |
| `zombie.characters.HitReactionNetworkAI` | `isEnabled` |
| `zombie.characters.IsoGameCharacter` | `Hit`, `OnAnimEvent_Footstep`, `addBlood`, `addHole`, `becomeCorpse`, `canRagdoll`, `canUseCurrentPoseForCorpse`, `checkUpdateModelTextures`, `die`, `dieNetwork`, `doDeferredMovement`, `hitConsequences`, `onHitByVehicle`, `postHitByVehicleUpdateStance`, `render`, `resetModelNextFrame`, `splatBloodFloor`, `splatBloodFloorBig`, `usePhysicHitReaction` |
| `zombie.characters.IsoPlayer` | `hitConsequences`, `postHitByVehicleUpdateStance` |
| `zombie.characters.IsoZombie` | `Hit`, `clothingItemChanged`, `dressInNamedOutfit`, `dressInPersistentOutfitID`, `hitConsequences`, `postHitByVehicleUpdateStance`, `resetForReuse`, `updateInternal` |
| `zombie.characters.NetworkCharacterAI` | `onDied` |
| `zombie.characters.NetworkCharacterAI$PostponedPacket` | `isNextServerSquareIndex` |
| `zombie.characters.animals.IsoAnimal` | `hitConsequences` |
| `zombie.core.opengl.ShaderProgram` | `compile`, `getLogInfo` |
| `zombie.core.opengl.ShaderUnit` | `compile`, `loadShaderFile` |
| `zombie.core.skinnedmodel.BaseGrappleable` | `getBearingFromGrappledTarget` |
| `zombie.core.skinnedmodel.DeadBodyAtlas` | `getBodyKey` |
| `zombie.core.skinnedmodel.DeadBodyAtlas$BodyTexture` | `render` |
| `zombie.core.skinnedmodel.DeadBodyAtlas$Checksummer` | `checksumToString` |
| `zombie.core.skinnedmodel.DeadBodyAtlas$RenderJob` | `renderMain` |
| `zombie.core.skinnedmodel.advancedanimation.AnimNode` | `getRandomAnim` |
| `zombie.core.skinnedmodel.advancedanimation.AnimatedModel` | `DrawCharSingular`, `addClothingItem`, `getAnimationPlayer`, `renderMain` |
| `zombie.core.skinnedmodel.advancedanimation.LiveAnimNode` | `selectRandomAnim` |
| `zombie.core.skinnedmodel.animation.AnimationPlayer` | `Update`, `UpdateSkinTransforms`, `onReleased`, `play`, `updateAnimation_SharedSkeleTrack`, `updateModelTransformsInternal` |
| `zombie.core.skinnedmodel.animation.AnimationTrack` | `get`, `getDeferredMovementFrameAt`, `getKeyframeSpan`, `startClip` |
| `zombie.core.skinnedmodel.animation.AnimationTrack$KeyframeSpan` | `lerp` |
| `zombie.core.skinnedmodel.model.ModelInstanceTextureCreator` | `createFullCharacterTexture`, `createFullItemTexture`, `init`, `isSimpleTexture`, `render` |
| `zombie.core.skinnedmodel.model.ModelMesh` | `Draw` |
| `zombie.core.skinnedmodel.model.jassimp.ImportedSkeleton` | `processAnimation` |
| `zombie.core.skinnedmodel.population.PopTemplateManager` | `addClothingItem` |
| `zombie.core.skinnedmodel.shader.Shader` | `setMatrixBlood1`, `startCharacter` |
| `zombie.core.textures.SmartTexture` | `calculate` |
| `zombie.inventory.InventoryItem` | `isHumanCorpse` |
| `zombie.iso.CorpseCount` | `corpseAdded`, `corpseRemoved` |
| `zombie.iso.IsoChunk` | `addBloodSplat` |
| `zombie.iso.IsoFloorBloodSplat` | `load` |
| `zombie.iso.IsoGridSquare` | `removeBlood` |
| `zombie.iso.IsoObject` | `getContainer`, `load`, `save`, `updateRenderInfoForObjectPicker` |
| `zombie.iso.IsoWallBloodSplat` | `render`, `save` |
| `zombie.iso.fboRenderChunk.FBORenderCell` | `performRenderTiles`, `renderOneLevel_Blood` |
| `zombie.iso.fboRenderChunk.FBORenderShadows` | `addShadow`, `endRender` |
| `zombie.iso.objects.IsoDeadBody` | `<init>`, `Grappled`, `addToWorld`, `getCorpseItemType`, `load`, `loadChange`, `reanimateZombieForGrapple`, `removeFromWorld`, `render`, `renderShadow`, `setCrawling`, `setFakeDead`, `setReanimateTime`, `updateRotting` |
| `zombie.iso.objects.IsoDoor` | `ToggleDoorActual`, `syncIsoObject` |
| `zombie.iso.objects.IsoFallingClothing` | `update` |
| `zombie.iso.objects.IsoThumpable` | `load` |
| `zombie.iso.objects.IsoZombieGiblets` | `update` |
| `zombie.iso.sprite.IsoSprite` | `render`, `renderBloodSplat` |
| `zombie.network.CoopMaster` | `getGarbageCollector` |
| `zombie.network.GameClient` | `receiveBloodSplatter` |
| `zombie.network.PacketTypes$PacketType` | `send` |
| `zombie.network.id.ObjectID` | `getObject` |
| `zombie.network.packets.character.DeadCharacterPacket` | `parseCharacterInventory`, `processClient` |
| `zombie.network.packets.character.DeadZombiePacket` | `postpone` |
| `zombie.network.packets.character.ZombieSynchronizationPacket` | `write` |
| `zombie.network.packets.hit.PlayerHitZombiePacket` | `parse`, `process`, `set` |
| `zombie.network.packets.hit.VehicleHitZombiePacket` | `process` |
| `zombie.popman.NetworkZombiePacker` | `send` |
| `zombie.popman.NetworkZombieSimulator` | `parseZombie`, `receivePacket` |

</details>

<details>
<summary><b>Viewpoint methods changed by SMB GORE 3D</b> (19 methods in 14 classes, only when Viewpoint is on)</summary>

| Viewpoint class | Methods |
|---|---|
| `viewpoint.models.CorpseCapture` | `draw` |
| `viewpoint.models.CorpsePose` | `drawable` |
| `viewpoint.models.Corpses` | `begin`, `poses` |
| `viewpoint.models.ModelCapture` | `capture` |
| `viewpoint.platform.GlProgram` | `link` |
| `viewpoint.platform.Shaders` | `read` |
| `viewpoint.render.CharacterTextures` | `ready` |
| `viewpoint.render.ModelDraws` | `reset` |
| `viewpoint.render.ModelPass` | `begin`, `prepare` |
| `viewpoint.render.RendererStart` | `run` |
| `viewpoint.world.Blood` | `age`, `walls` |
| `viewpoint.world.Flames` | `snapshot` |
| `viewpoint.world.FloorBlood` | `shown`, `texture`, `tint` |
| `viewpoint.world.FloorGather` | `bloodPrint` |

</details>

## Known limits

- **Turn it on in MODS on the main menu, then restart the game.** If SMB GORE is on only in your save, its Java part
  arrives too late: the mod stays off and the game says so.
- With the **Host** button, only the SMB Java mods you already approved run on that server (see Multiplayer above).
- Other gore, blood or ragdoll mods conflict with it.
- Running zombies over with a car is off by default in Sandbox.
- Tested on Project Zomboid **42.22.2** and **42.23** with ZombieBuddy **2.3.4**, and SMB GORE 3D with Viewpoint **0.1.7** and the Viewpoint update for 42.23.

## Verify it yourself

Both jars in `Contents/` can be rebuilt from `source/` and come out **byte-for-byte identical**:

| File | SHA-256 | Built by |
|---|---|---|
| `Contents/mods/SMB_GORE/42/media/java/SMB_GORE.jar` | `DFF4785AD488D04E4DCD4F133CC585D3DF494624EBA2AFA11FA47CBDC7BAA3D7` | `source/Tools/build_gore.py` |
| `Contents/mods/SMB_GORE3D/42/media/java/client/SMB_GORE3D.jar` | `3CAF13589D72CCC92C1A829E88E89819D469C3792138C74C326851EAC0EA52D2` | `source/Tools/build_gore.py` |

**What you need**

- Windows with Python 3.10 or newer
- [Microsoft Build of OpenJDK](https://learn.microsoft.com/java/openjdk/download) 25.0.4
- `projectzomboid.jar` from Project Zomboid **42.22.2** (in the game folder), SHA-256
  `3C4A7C5F149D784758C6FB5F8FA85F3A21D572E38BC081400E89035F8120D287`
- `ZombieBuddy.jar` **2.3.4** (`mods/ZombieBuddy/libs/ZombieBuddy.jar` in the ZombieBuddy Workshop item), SHA-256
  `EB79B9876332010733A8E0D7CE4FE0377846059A9E28859029E2A0FB449F6CF2`
- `Viewpoint.jar` **0.1.7** (`mods/Viewpoint/42/media/java/client/Viewpoint.jar` in the Viewpoint Workshop item), SHA-256
  `8D0D5A73227D3BA0724CAB076F621435EBAED8ED2C73BFAF7D32A90B0A249E1F`, only to compile the 3D layer

The script refuses other versions of those files. It compiles each jar twice to make sure the bytes are the same, scans
the classes for anything outside ZombieBuddy's own system (Instrumentation, class transformers, ASM), runs a table proof
that every `@Patch` matches exactly the intended method with ZombieBuddy's own matcher, and compares both jars with the
ones in `Contents/`.

**Command** (from the repository root)

```powershell
python -I .\source\Tools\build_gore.py --game-jar '<game folder>\projectzomboid.jar' `
  --zombiebuddy-jar '<ZombieBuddy Workshop folder>\mods\ZombieBuddy\libs\ZombieBuddy.jar' `
  --viewpoint-jar '<Viewpoint Workshop folder>\mods\Viewpoint\42\media\java\client\Viewpoint.jar' `
  --jdk '<jdk-25.0.4>' --out .\out
```

It ends with `SAME_AS_CONTENTS` when the jars you built are identical to the ones players download.

## What's in each folder

```
Contents/                              exactly what the Steam Workshop delivers (same bytes)
  mods/SMB_GORE/42/mod.info              requires ZombieBuddy, points to the jar and its package
  mods/SMB_GORE/42/media/java/           SMB_GORE.jar
  mods/SMB_GORE/42/media/lua/            Sandbox options, the Java switch, warnings and multiplayer glue
  mods/SMB_GORE/42/media/                animations (.x), AnimSets, textures and data tables
  mods/SMB_GORE3D/42/media/java/client/  SMB_GORE3D.jar, the optional Viewpoint layer
source/
  Development/java/src/                  the Java source of SMB_GORE.jar
  Development/java/mesa/                 the two table proofs the build runs and unit tests it does not run (not shipped)
  Development/gore3d/src/                the Java source of SMB_GORE3D.jar
  Tools/build_gore.py                    the build script above
```

`Contents/mods/SMB_GORE/42/media/SMBGORE/chao.txt` is a 75 MB data table; GitHub shows a size warning for it.

## License

SIMBAproduz's code and original work are under [GPL-3.0](LICENSE).

Project Zomboid and its assets belong to The Indie Stone. The animations are made for the game's own skeleton, and
where files in `Contents/` are built from the game's skeleton, meshes or textures (for example the stump and
body-piece meshes in `media/models_X/skinned/SMBGORE/`), that part remains theirs and the GPL does not apply to it.

---

<p align="center">
  Made by <a href="https://simbaproduz.com">SIMBAproduz</a>
</p>
