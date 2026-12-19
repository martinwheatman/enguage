# Wikipedia (Faceabot)

- **Maintained by:** Faceabot, a third party
- **Server:** https://faceabot.com/tools-mcp/wikipedia (registry name `com.faceabot/wikipedia`)
- **Say:** `connect faceabot wikipedia`

See the [MCP README](../README.md) for how connecting works and for the commands that work with every server.

> **Community maintained.** This server is not run by Wikipedia or the Wikimedia Foundation. It is published by a third
> party, was found through the public MCP registry, and has not been reviewed. It can change
> or disappear without notice, and it sees whatever you ask it. Use it at your own risk.

## Connecting

Say `connect faceabot wikipedia`. Its registry entry says no key is needed.

## Shortcuts

It answers the **lookup** role. Say a title in "double quotes" to keep its capitals.

| Say | Does |
|---|---|
| look up ADA LOVELACE · look ADA LOVELACE up · what does wikipedia say about ADA LOVELACE · tell me about ADA LOVELACE from wikipedia | reads the page's summary (`wiki_summary`) |
| search wikipedia for WORDS · find WORDS on wikipedia · is there a wikipedia page on WORDS | lists matching pages (`wiki_search`) |
| read the wikipedia article on WORDS · read the wikipedia page on WORDS | reads the article (`wiki_article`) |

These do not replace Enguage's own "what is ..." lookups, which are unchanged.

Tool and parameter names are from the tool list this server returned when connected on 18 Dec 2026. Tested by `etc/test/mcp_faceabot_wikipedia.txt` against `etc/test/mcp/faceabot_wikipedia.json`.
