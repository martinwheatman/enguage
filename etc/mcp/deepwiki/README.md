# DeepWiki

- **Maintained by:** its publisher, Cognition
- **Server:** https://mcp.deepwiki.com/mcp
- **Say:** `connect deepwiki`

See the [MCP README](../README.md) for how connecting works and for the commands that work with every server.

## Connecting

Say `connect deepwiki`. No sign-in is needed. It answers questions about public GitHub
repositories.

## Shortcuts

It answers the **code** role. Say a repository as "owner/name", in double quotes.

| Say | Does |
|---|---|
| ask about the repository "facebook/react" saying QUESTION · ask deepwiki about "facebook/react" saying QUESTION | answers a question about it (`ask_wiki_question`) |
| what topics does the repository "facebook/react" have · what does deepwiki have on "facebook/react" | lists its documentation topics (`read_wiki_structure`) |
| read about the repository "facebook/react" · read the deepwiki page for "facebook/react" | reads its documentation (`read_wiki_contents`) |

Tool and parameter names are from the tool list this server returned when connected on 18 Dec 2026. Tested by `etc/test/mcp_deepwiki.txt` against `etc/test/mcp/deepwiki.json`.
