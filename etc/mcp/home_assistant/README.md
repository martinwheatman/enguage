# Home Assistant

- **Maintained by:** Official: your own Home Assistant is the server
- **Server:** `https://YOUR-HOME-ASSISTANT/api/mcp`
- **Say:** `connect home assistant`

See the [MCP README](../README.md) for how connecting works and for the commands that work with every server.

## Why it needs setting up

The server is your own hub, so its address is yours, and it must be reachable from where
Enguage runs. Turn on the Model Context Protocol Server integration in Home Assistant first:
https://www.home-assistant.io/integrations/mcp_server/

## Connecting

**This does not work yet.** Home Assistant identifies an application by a published
"client ID metadata document" and gives relative addresses in its sign-in details. Enguage's
sign-in handles neither so far.

When it does, the entry in `mcp/servers.json` will be:

    {"home_assistant": {"url": "https://YOUR-HOME-ASSISTANT/api/mcp"}}

## Shortcuts

None are shipped yet. Shortcuts are only written against a server's real tool list, and this
one has not been recorded. Until then every tool works in the generic form
(`what can you do with home assistant`, then `use home assistant TOOL with ...`).

To record its tools so that shortcuts and tests can be written:

    set mcp mode to record
    connect home assistant

That writes `etc/test/mcp/home_assistant.json`.

It is intended to answer the **home** role.
