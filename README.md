![no-server-blocks](docs/images/banner.png)

# no-server-blocks

Java agent that turns off Mojang's server blocklist in the Minecraft client. It works on every release from 1.7.2 to 26.4.1, with or without a mod loader.

It makes two changes while the game loads:

- `isBlockedServerHostName` always returns `false`.
- The client no longer downloads the blocklist from `sessionserver.mojang.com/blockedservers`.

Releases before 1.7.2 have no blocklist, so the agent does nothing there.

## Install

Download the `.jar` from the [latest release](https://github.com/jakeayy/no-server-blocks/releases/latest) and put it in a folder where it can stay. Do not put it in `mods`.

You will add one JVM argument to your launcher:

```
-javaagent:/path/to/no-server-blocks.jar
```

Use the full path to your file. If the path contains spaces, put the whole argument in quotes:

```
"-javaagent:C:/Users/Steve/My Games/no-server-blocks.jar"
```

### Prism Launcher

1. Select your instance and click **Edit**.

   ![Prism Launcher main window with an instance selected](docs/images/prism-main.png)

2. Open **Settings**, then the **Java** tab.
3. Tick **Java Arguments** and enter the `-javaagent` argument.

   ![Java Arguments field in the instance settings](docs/images/prism-java-arguments.png)

4. Close the window and launch the game.

To cover all instances at once, set the same field in the global **Settings** of the launcher.

The Flatpak version of Prism can only read some folders. If the game does not start, move the `.jar` into the instance folder.

### Minecraft Launcher

1. Open **Minecraft: Java Edition** and go to the **Installations** tab.
2. Hover over your installation, click **⋯**, then **Edit**.
3. Click **More options**.
4. In **JVM arguments**, go to the end of the existing text, add a space and enter the `-javaagent` argument.
5. Click **Save** and launch the game.

## Check that it works

Join or ping any server. The game log then contains one of these lines:

```
[no-server-blocks] Disabled blocklist download in com/mojang/patchy/MojangBlockListSupplier
[no-server-blocks] Disabled blocklist download in com/mojang/patchy/BlockedServers
```

The first is for 1.17 and later, the second for older releases.

## Build

Requires JDK 17 or later.

```
./gradlew build
```

The `.jar` is written to `build/libs`. The tests run the agent against each version of Mojang's library that contains the blocklist.

## License

[MIT](LICENSE).

This agent does not contain any Minecraft code and does not infringe any copyright. It is not subject to the Minecraft End User License Agreement (EULA). It is not affiliated with or endorsed by Mojang or Microsoft.
