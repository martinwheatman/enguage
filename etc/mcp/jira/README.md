# Jira and Confluence (Atlassian)

- **Maintained by:** Official, run by Atlassian
- **Server:** see https://github.com/atlassian/atlassian-mcp-server for the current address
- **Say:** `connect jira`

See the [MCP README](../README.md) for how connecting works and for the commands that work with every server.

## Connecting

The address has changed during 2026, so it is not built in. Take it from Atlassian's page and add it to `mcp/servers.json` in the writable folder:

    {"jira": {"url": "ADDRESS-FROM-ATLASSIAN"}}

Then say `connect jira`, sign in in the browser, and say `done`.

Atlassian's notes: https://github.com/atlassian/atlassian-mcp-server

## Shortcuts

None are shipped yet. Shortcuts are only written against a server's real tool list, and this
one has not been recorded. Until then every tool works in the generic form
(`what can you do with jira`, then `use jira TOOL with ...`).

To record its tools so that shortcuts and tests can be written:

    set mcp mode to record
    connect jira

That writes `etc/test/mcp/jira.json`.

It is intended to answer the **tickets** role.
