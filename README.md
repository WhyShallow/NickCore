# NickCore

A lightweight and persistent Minecraft nickname management plugin by WhyShallow.

NickCore targets Paper 26.1.2 and Java 25. Nicknames are stored against player UUIDs in SQLite; account names and authentication identities are never changed.

## Requirements and installation

- Paper 26.1.2 (API `26.1.2.build.74-stable`) or a compatible later 26.1.2 build
- Java 25

Build with `./gradlew build`. Copy `build/libs/NickCore-1.0.0.jar` to the server's `plugins/` directory and start the server. NickCore creates `plugins/NickCore/config.yml` and `plugins/NickCore/nickcore.db` on startup.

## Commands

| Command | Description |
| --- | --- |
| `/nick <username> <new nickname>` | Set a nickname; the nickname may contain spaces |
| `/nick reset <username>` | Remove a saved nickname |
| `/nick reload` | Reload settings and messages |

Database file location is read on startup; restart the server to apply a changed `database.file`.

## Permissions

All permissions default to operators. Their defaults can be changed in `permission-defaults` in `config.yml`.

| Permission | Description |
| --- | --- |
| `nickcore.use` | Use NickCore commands |
| `nickcore.set` | Set nicknames |
| `nickcore.reset` | Reset nicknames |
| `nickcore.reload` | Reload configuration |
| `nickcore.bypass` | Bypass configured nickname rules (not color permission or formatting safety) |
| `nickcore.color` | Use configured legacy nickname colors |

## Configuration

`config.yml` includes length limits, an allowed-character regular expression, forbidden words and characters, space and color settings, offline support, the SQLite file path, permission defaults, and customizable messages. By default, permitted colors use safe ampersand legacy codes such as `&a` and `&l`; nickname input is never parsed as MiniMessage and section-sign codes are rejected.

Known offline players are those whose UUID and most recent username NickCore has recorded when they joined with the plugin enabled. NickCore does not make profile-service requests for unknown names.

## Display behavior and limitations

NickCore updates Paper's Adventure display name and player-list name. A display name is not an account name and does not change authentication, skins, or the player's UUID. The overhead nameplate is not renamed by these APIs. Chat plugins may choose their own formatting and may ignore the display name; integrations should use the player's Adventure display name (or NickCore's API if one is added in a future release). NickCore does not modify packets, teams, or other player properties.

SQLite work, including startup initialization and join lookups, runs asynchronously. Player changes and command feedback are applied on the server thread.
