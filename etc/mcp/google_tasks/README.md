# Google Tasks

- **Maintained by:** Official, run by Google
- **Server:** see Google's table of servers: https://developers.google.com/workspace/guides/mcp-server-tools
- **Say:** `connect google tasks`

See the [MCP README](../README.md) for how connecting works and for the commands that work with every server.

## Why it needs setting up

Google only lets an application it knows sign people in, so this server will not accept a
client that registers itself. You create that application once, in your own Google Cloud
project, and give Enguage its ID and secret. Nobody else can use them.

## Connecting

1. Follow Google's guide: https://developers.google.com/workspace/guides/configure-mcp-servers
   Enable the API it names, set up the OAuth consent screen, and create an OAuth client
   marked for use by an AI agent. Add `http://localhost:8976/callback` as a redirect address.
2. Put the client in `mcp/servers.json` in Enguage's writable folder:

       {"google_tasks": {"client_id": "YOUR-ID", "client_secret": "YOUR-SECRET", "url": "ADDRESS-FROM-GOOGLE"}}

3. Say `connect google tasks`, sign in to Google in the browser that opens, then say `done`.

While the Google project is in testing, Google may ask you to sign in again every few days.

## Shortcuts

None are shipped yet. Shortcuts are only written against a server's real tool list, and this
one has not been recorded. Until then every tool works in the generic form
(`what can you do with google tasks`, then `use google tasks TOOL with ...`).

To record its tools so that shortcuts and tests can be written:

    set mcp mode to record
    connect google tasks

That writes `etc/test/mcp/google_tasks.json`.

It is intended to answer the **tasks** role.
