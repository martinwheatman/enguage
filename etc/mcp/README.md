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

## Saying it naturally: roles

The generic form works for every tool but is stilted. For the common things, say what you
would normally say; a **role** maps it to whichever connected service does that job.

| Role | For example | Answered by |
|---|---|---|
| mail | do i have any new email · email ruth saying running late · delete that email | [Gmail](gmail/README.md) |
| tasks | remind me to buy milk · what is on my to do list · tick milk off my list | [Todoist](todoist/README.md) |
| notes | search my notes for the boiler · read the first note | [Notion](notion/README.md) |
| weather | what is the weather in leeds · do i need an umbrella in leeds tomorrow | [Weather](weather/README.md) |
| lookup | look up ada lovelace · read the wikipedia article on the pennines | [Wikipedia](faceabot_wikipedia/README.md) |
| code | what topics does the repository "facebook/react" have | [DeepWiki](deepwiki/README.md) |

If two connected services do the same job, say `use todoist for tasks`. `check todoist
shortcuts` reports any that no longer match the service's tools.

## Supported services

| Service | Maintained by | Sign-in | Shortcuts |
|---|---|---|---|
| [Gmail](gmail/README.md) | Google | your own Google client | mail |
| [Google Calendar](calendar/README.md) | Google | your own Google client | not yet |
| [Google Tasks](google_tasks/README.md) | Google | your own Google client | not yet |
| [Google Contacts](contacts/README.md) | Google | your own Google client | not yet |
| [Google Maps](maps/README.md) | Google | your own Google client | not yet |
| [Slack](slack/README.md) | Slack | your own Slack app | not yet |
| [Notion](notion/README.md) | Notion | browser | notes |
| [Todoist](todoist/README.md) | Doist | browser | tasks |
| [Linear](linear/README.md) | Linear | browser | not yet |
| [Asana](asana/README.md) | Asana | browser | not yet |
| [Jira](jira/README.md) | Atlassian | browser | not yet |
| [Home Assistant](home_assistant/README.md) | you | not working yet | not yet |
| [Weather](weather/README.md) | community | none | weather |
| [Wikipedia](faceabot_wikipedia/README.md) | community | none | lookup |
| [DeepWiki](deepwiki/README.md) | Cognition | none | code |

## How it fits together

- `etc/rpts/mcp/` holds the hand-written repertoires: the commands above, and one per role.
- `etc/mcp/SERVER/` holds a service's README, its `roles.txt` (what each role action is to
  that service) and an optional `pack.txt` of signs that name the service.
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

Each service with shortcuts has its own suite, `etc/test/mcp_SERVICE.txt`. It uses "set mcp
mode to dry", which needs only the stored contract: every phrase must become a call to a tool
that contract has, with arguments it accepts, and nothing is sent.

Set `ENGUAGE_MCP_DEBUG=1` to print each request to a server, with its arguments, on
standard error.
