# Wikipedia (third-party servers)

- **Maintained by:** Community maintained
- **Server:** found by search: registry names include `com.faceabot/wikipedia`
- **Say:** `connect wikipedia`

See the [MCP README](../README.md) for how connecting works and for the commands that work with every server.

> **Community maintained.** This server is not run by Wikipedia or the Wikimedia Foundation. It is published by a third
> party, was found through the public MCP registry, and has not been reviewed. It can change
> or disappear without notice, and it sees whatever you ask it. Use it at your own risk.

## Connecting

Several publishers offer one, so none is built in:

    search integrations for wikipedia
    tell me about faceabot wikipedia
    connect faceabot wikipedia

Some need no sign-in, some open a browser, and some need a key, which `tell me about` reports.

## Shortcuts

None are shipped yet. Shortcuts are only written against a server's real tool list, and this
one has not been recorded. Until then every tool works in the generic form
(`what can you do with faceabot wikipedia`, then `use faceabot wikipedia TOOL with ...`).

To record its tools so that shortcuts and tests can be written:

    set mcp mode to record
    connect faceabot wikipedia

That writes `etc/test/mcp/faceabot_wikipedia.json`.

It is intended to answer the **lookup** role.
