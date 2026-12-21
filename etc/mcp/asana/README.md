# Asana

- **Maintained by:** Official, run by Asana
- **Server:** https://mcp.asana.com/mcp
- **Say:** `connect asana`

See the [MCP README](../README.md) for how connecting works and for the commands that work with every server.

## Connecting

Say `connect asana`, sign in in the browser that opens, then say `done`. Whether it accepts a client that registers itself has not been tried.

Its own notes: https://developers.asana.com/docs/using-asanas-mcp-server

## Shortcuts

None are shipped yet. Shortcuts are only written against a server's real tool list, and this
one has not been recorded. Until then every tool works in the generic form
(`what can you do with asana`, then `use asana TOOL with ...`).

To record its tools so that shortcuts and tests can be written:

    set mcp mode to record
    connect asana

That writes `etc/test/mcp/asana.json`.

It is intended to answer the **tickets** role.
