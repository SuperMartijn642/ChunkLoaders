### Chunk Loaders 1.3.0
- The 'doRandomTicks' config option now works: turning it off stops chunk loaders from random ticking their chunks
- Added player markers showing position and facing to the chunk loader map and screens
- Fixed chunk loaders sometimes staying active after being removed
- Fixed chunk loaders sometimes losing their selected chunks when their chunk unloads
- Fixed mod being allowed to load on unsupported Minecraft versions
- Fixed inactivity timeout not applying correctly when several players were last active at the same time
- Fixed chunks staying loaded because of players who had gone inactive
- Fixed chunks selected by operators for inactive players still getting loaded
- Fixed chunk loader screen showing wrong owners for chunks after breaking a chunk loader
- Fixed German, Italian and Simplified Chinese block names not being used
- Fixed chunks staying loaded after a chunk loader radius was lowered in the config
- Fixed chunk loaders whose block had disappeared staying registered and keeping chunks loaded
- Fixed game freezing when opening the chunk loader screen while player profiles were being looked up
- Fixed chunk loaders not random ticking their chunks when ServerCore is installed

### Chunk Loaders 1.2.9
- Players will now receive a message if their chunk loaders were disabled due to inactivity timeout since they last logged in
- Fixed players' inactivity timeout not being reset when they log in after a server restart
- Added Turkish translations (thanks to RuyaSavascisi!)
- Updated Russian translations (thanks to mpustovoi!)
- Updated Korean translations (thanks to kirito5572!)

### Chunk Loaders 1.2.8a
- Fixed chunk loaders in dimensions from Multiworld not getting loaded properly

### Chunk Loaders 1.2.8
- Added Japanese translations (thanks to ALFECLARE!)
- Added workaround for Create contraptions moving chunk loaders

### Chunk Loaders 1.2.7a
- Fixed crash on startup when Jade is installed

### Chunk Loaders 1.2.7
- Updated Russian translations (thanks to Andrew-71!)
- Fixed text extending past the width of the gui background in certain languages
- Fixed chunk loader data not getting synced when going through the end portal to the overworld

### Chunk Loaders 1.2.6
- Chunk overwrite tooltip now displays shift key instead of crouch keybind

### Chunk Loaders 1.2.5
- Fixed player skins not rendering sometimes

### Chunk Loaders 1.2.4
- Fixed missing player skins and names inside chunk loader guis
- Added Ukrainian translations (thanks to SKZGx!)

### Chunk Loaders 1.2.3b
- Fixed lag spike when loading a chunk

### Chunk Loaders 1.2.3a
- Fixed mixin crash on startup

### Chunk Loaders 1.2.3
- Initial release of Chunk Loaders for Fabric
