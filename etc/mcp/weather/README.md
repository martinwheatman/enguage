# Weather (Pipeworx, using Open-Meteo)

- **Maintained by:** Pipeworx, a third party
- **Server:** https://gateway.pipeworx.io/weather/mcp (registry name `io.github.pipeworx-io/weather`, source https://github.com/pipeworx-io/mcp-weather)
- **Say:** `connect weather`

See the [MCP README](../README.md) for how connecting works and for the commands that work with every server.

> **Community maintained.** This server is not run by a national weather service. It is published by a third
> party, was found through the public MCP registry, and has not been reviewed. It can change
> or disappear without notice, and it sees whatever you ask it. Use it at your own risk.

## Connecting

Say `connect weather`. No sign-in is needed. The publisher limits calls made without a key;
if you get a key from them, add it to `mcp/servers.json` in Enguage's writable folder:

    {"weather": {"headers": {"Authorization": "Bearer YOUR-KEY"}}}

## Shortcuts

It answers the **weather** role. A place must be named: there is no "here" yet.

| Say | Does |
|---|---|
| what is the weather in LEEDS · what is the temperature in LEEDS · is it raining in LEEDS | current conditions (`get_weather`) |
| what is the weather in LEEDS today · will it rain in LEEDS today · do i need an umbrella in LEEDS | today's forecast (`get_forecast`, 1 day) |
| what is the weather in LEEDS tomorrow · will it rain in LEEDS tomorrow | through tomorrow (`get_forecast`, 2 days) |
| what is the forecast for LEEDS · what will the weather be like in LEEDS | three days (`get_forecast`) |
| what is the weather in LEEDS this week · what is the forecast for LEEDS this week | seven days (`get_forecast`) |

Tool and parameter names were read from the `tools.json` the publisher ships in its repository on 6 Nov 2026, not from a live connection. Tested by `etc/test/mcp_weather.txt` against `etc/test/mcp/weather.json`.
