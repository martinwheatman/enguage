# Weather (Pipeworx, using Open-Meteo)

- **Maintained by:** Community maintained
- **Server:** https://gateway.pipeworx.io/weather/mcp (registry name `io.github.pipeworx-io/weather`)
- **Say:** `connect weather`

See the [MCP README](../README.md) for how connecting works and for the commands that work with every server.

> **Community maintained.** This server is not run by a weather service. It is published by a third
> party, was found through the public MCP registry, and has not been reviewed. It can change
> or disappear without notice, and it sees whatever you ask it. Use it at your own risk.

## Connecting

Say `connect weather`. No sign-in is needed. Its listing mentions a limit on calls without a key; if you get one from the publisher, add it to `mcp/servers.json` in the writable folder:

    {"weather": {"headers": {"Authorization": "Bearer YOUR-KEY"}}}

## Shortcuts

None are shipped yet. Shortcuts are only written against a server's real tool list, and this
one has not been recorded. Until then every tool works in the generic form
(`what can you do with weather`, then `use weather TOOL with ...`).

To record its tools so that shortcuts and tests can be written:

    set mcp mode to record
    connect weather

That writes `etc/test/mcp/weather.json`.

It is intended to answer the **weather** role.
