# Slack

- **Maintained by:** Official, run by Slack
- **Server:** https://mcp.slack.com/mcp
- **Say:** `connect slack`

See the [MCP README](../README.md) for how connecting works and for the commands that work with every server.

## Why it needs setting up

Slack does not let a client register itself, and a workspace's admins decide which
applications may connect. You create a Slack app once and give Enguage its ID and secret.

## Connecting

1. Follow Slack's guide: https://docs.slack.dev/ai/slack-mcp-server/
   Create an app at api.slack.com/apps, add `http://localhost:8976/callback` as a redirect
   address, add the user scopes the guide lists, and turn on the Model Context Protocol
   setting. Slack may insist on an https redirect address; this has not been tried.
2. Put the app in `mcp/servers.json` in Enguage's writable folder:

       {"slack": {"client_id": "YOUR-ID", "client_secret": "YOUR-SECRET"}}

3. Say `connect slack`, approve it in the browser, then say `done`.

## Shortcuts

None are shipped yet. Shortcuts are only written against a server's real tool list, and this
one has not been recorded. Until then every tool works in the generic form
(`what can you do with slack`, then `use slack TOOL with ...`).

To record its tools so that shortcuts and tests can be written:

    set mcp mode to record
    connect slack

That writes `etc/test/mcp/slack.json`.

It is intended to answer the **messages** role.
