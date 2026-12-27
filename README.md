# Remembertories

Client-side Fabric inventory layouts and preferred slots. Save your inventory, order saved layouts, cycle ghost previews, and let the sorter restore preferred positions without opening a screen. Supports modded items by registry identity and component data, with same-family fallback. Normal server-validated inventory actions only; pause when actions are not accepted.

## Development
- Java 25, Gradle wrapper, Fabric Loom.
- Build: `./gradlew -Pminecraft_version=26.2 build` or `./gradlew -Pminecraft_version=26.3 build`.
- Settings live in the local Minecraft config directory. Never shared with a server.

Not released. Verify with a disposable world first.
