# Notion

- **Maintained by:** Official, run by Notion
- **Server:** https://mcp.notion.com/mcp
- **Say:** `connect notion`

See the [MCP README](../README.md) for how connecting works and for the commands that work with every server.

## Connecting

Say `connect notion`, sign in and choose a workspace in the browser that opens, then say `done`. Nothing needs registering.

Notion's notes: https://developers.notion.com/guides/mcp/build-mcp-client

## Shortcuts

Notion answers the **notes** role.

| Say | Does |
|---|---|
| search my notes for WORDS · find my notes on WORDS · what do my notes say about WORDS | searches the workspace (`notion-search`) |
| search notion for WORDS · find WORDS in notion | the same, naming Notion |
| read THAT note · open THAT note · open it in notion | reads a page (`notion-fetch`) |

Adding and listing notes are not offered: creating a page needs a nested argument that has not been mapped yet.

Tool and parameter names were checked against the Notion connector's live tool list on 19 Dec 2026. Tested by `etc/test/mcp_notion.txt` against `etc/test/mcp/notion.json`.
