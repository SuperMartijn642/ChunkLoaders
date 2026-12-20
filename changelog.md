### Chunk Loaders 1.3.0
- The 'doRandomTicks' config option now works: turning it off stops chunk loaders from random ticking their chunks
- Added player markers showing position and facing to the chunk loader map and screens
- Fixed chunk loaders unloading the oldest chunks once more than 25 chunks were loaded in a dimension
- Fixed chunk loaders sometimes staying active after being removed
- Fixed inactivity timeout not applying correctly when several players were last active at the same time
- Fixed chunks staying loaded because of players who had gone inactive
- Fixed chunks selected by operators for inactive players still getting loaded
- Fixed chunk loader screen showing wrong owners for chunks after breaking a chunk loader
- Fixed German, Italian and Simplified Chinese block names not being used
- Fixed Italian translations not being loaded
- Fixed chunks staying loaded after a chunk loader radius was lowered in the config
- Fixed chunk loaders whose block had disappeared staying registered and keeping chunks loaded
- Fixed game freezing when opening the chunk loader screen while player profiles were being looked up

### Chunk Loaders 1.2.9a
- Fixed player activity times not being read correctly when restarting server

### Chunk Loaders 1.2.9
- Players will now receive a message if their chunk loaders were disabled due to inactivity timeout since they last logged in
- Fixed players' inactivity timeout not being reset when they log in after a server restart
- Added Turkish translations (thanks to RuyaSavascisi!)
- Updated Russian translations (thanks to mpustovoi!)
- Updated Korean translations (thanks to kirito5572!)

### Chunk Loaders 1.2.8b
- Fixed chunk loaders not working if there were no loaded chunks when the last save occurred

### Chunk Loaders 1.2.8a
- Fixed chunk loader data not being sent after a player respawns

### Chunk Loaders 1.2.8
- Added Japanese translations (thanks to ALFECLARE!)
- Added workaround for Create contraptions moving chunk loaders

### Chunk Loaders 1.2.7
- Updated Russian translations (thanks to Andrew-71!)
- Fixed text extending past the width of the gui background in certain languages

### Chunk Loaders 1.2.6
- Chunk overwrite tooltip now displays shift key instead of crouch keybind

### Chunk Loaders 1.2.5
- Fixed player skins not rendering sometimes

### Chunk Loaders 1.2.4
- Fixed missing player skins and names inside chunk loader guis
- Added Ukrainian translations (thanks to SKZGx!)

### Chunk Loaders 1.2.3
- Updated to core library 1.1
- Fixed crash for blocks without a map color

### Chunk Loaders 1.2.2
- Added a config option to disable the chunk loader map
