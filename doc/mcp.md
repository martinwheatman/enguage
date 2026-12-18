# Using MCP servers

Enguage can call the tools of any [Model Context Protocol](https://modelcontextprotocol.io)
server in plain language. Nothing here uses an LLM: a server's tool list is turned into a
repertoire, and each utterance maps onto one tool call.

<pre>
> connect notion.
Ok, your browser is open, sign in to notion then say done.
> done.
Ok, notion is connected, it has 14 tools.
> what can you do with notion.
> tell me about notion search.
> use notion search with query shopping list.
> search notion for shopping list.
</pre>

| Say | To |
|---|---|
| search integrations for WORDS | look servers up in the public MCP registry |
| connect SERVER, then done | sign in (in your browser) and generate its repertoire |
| what is connected / disconnect SERVER | list or remove servers |
| what can you do with SERVER | list its tools |
| tell me about SERVER TOOL | describe a tool and its parameters |
| use SERVER TOOL with PARAMETER VALUE with PARAMETER VALUE | call a tool |
| go ahead / cancel | a tool that is not read-only is read back first |
| say more | hear the rest of a long reply |
| refresh SERVER | pick up changes to a server's tools |
| when i say X use SERVER TOOL with ... | teach a shortcut |

Parameters are named in words ("thread id" for `threadId`) and separated by "with", "and"
or a comma; "with" is safest, as the engine may split an utterance at "and". If a tool has
one required parameter its name can be left out. Text said in "double quotes" is passed on
exactly as written. "it", "the first one" and so on refer to the last result.

## How it fits together

- `etc/rpts/mcp/` holds the hand-written repertoire for the commands above, and optional
  `packs/SERVER.pack` shortcut files.
- `org/enguage/util/mcp/` is reached through `perform "mcp ..."`. It speaks the protocol,
  signs in, and keeps identifiers, addresses and tokens to itself.
- Connecting writes `rpts/mcp/SERVER.txt` in the writable folder: three signs per tool.
- Servers not built in go in `mcp/servers.json` in the writable folder:
  `{"name": {"url": "https://..."}}`, with `client_id` and `client_secret` where a
  provider needs a registered client, or `"command"` for a local server.

## Testing

`etc/test/mcp.txt` runs offline: "set mcp mode to replay" answers every call from
`etc/test/mcp/SERVER.json`, and "what did you just call" asserts the call that was made.
"set mcp mode to record" writes that file from a live server.

Set `ENGUAGE_MCP_DEBUG=1` to print each request to a server, with its arguments, on
standard error.
