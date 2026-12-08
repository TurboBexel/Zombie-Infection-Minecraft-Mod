# Zombie Infection (Fabric, Minecraft 1.21.11)

Survive 10 minutes against waves of zombies using 30 guns. Win = 1 star. Spend stars to unlock better guns.

## How to play
- `/zinfect start easy|normal|hard|impossible`  (default normal) - starts a match for everyone online
- `/zinfect shop`   - opens the gun menu (click an owned gun to take it, click a locked gun to buy it with stars)
- `/zinfect stars`  - shows your stars
- `/zinfect stop`   - cancels the match
- Test helpers (while DEBUG_COMMANDS = true in ZInfect.java): `/zinfect addstars 20`, `/zinfect unlockall`
- Hold right-click to shoot. Headshots do double damage.
- World difficulty must NOT be Peaceful.

Difficulties: Easy / Normal = more damage and zombies. Hard = zombies smash weak blocks (dirt, wood, glass, cobble).
Impossible = zombies smash every breakable block and hit very hard.

## Build the .jar with no setup (GitHub)
1. Make a free account at github.com, click New repository (any name), create it.
2. Click "uploading an existing file", unzip this project and drag EVERYTHING in (including the .github folder).
   If the .github folder does not upload: Add file > Create new file, type `.github/workflows/build.yml`, paste the contents of that file.
3. Open the Actions tab. A "Build mod" run starts automatically (about 3-5 minutes).
4. Green check = open the run, download "zombie-infection-jar" at the bottom, unzip it.
5. Put `zombie-infection-0.1.0.jar` (NOT the -sources one) into your mods folder.
6. You also need Fabric Loader and Fabric API for 1.21.11 installed.

Red X = open the run, copy the error text and send it to Claude.

## Release checklist
- Set `DEBUG_COMMANDS = false` in ZInfect.java
- Replace placeholder textures in src/main/resources/assets/zinfect/textures/item/
- Edit gun stats in Guns.java, difficulty values in InfectionLevel.java
