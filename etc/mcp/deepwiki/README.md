# DeepWiki

- **Maintained by:** Run by its publisher, Cognition
- **Server:** https://mcp.deepwiki.com/mcp
- **Say:** `connect deepwiki`

See the [MCP README](../README.md) for how connecting works and for the commands that work with every server.

## Connecting

Say `connect deepwiki`. No sign-in is needed. It answers questions about public GitHub repositories and is mainly useful for trying things out.

## Shortcuts

None are shipped yet. Shortcuts are only written against a server's real tool list, and this
one has not been recorded. Until then every tool works in the generic form
(`what can you do with deepwiki`, then `use deepwiki TOOL with ...`).

To record its tools so that shortcuts and tests can be written:

    set mcp mode to record
    connect deepwiki

That writes `etc/test/mcp/deepwiki.json`.
