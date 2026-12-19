# Todoist

- **Maintained by:** Official, run by Doist
- **Server:** https://ai.todoist.net/mcp
- **Say:** `connect todoist`

See the [MCP README](../README.md) for how connecting works and for the commands that work with every server.

## Connecting

Say `connect todoist`, sign in to Todoist in the browser that opens, then say `done`. Nothing needs registering.

Doist's notes: https://github.com/Doist/todoist-mcp

## Shortcuts

Todoist answers the **tasks** role, so these work without naming it.

| Say | Does |
|---|---|
| add WORDS to my to do list · add WORDS to my list · put WORDS on my list · remind me to WORDS · new task WORDS | adds a task (`add-tasks`) |
| what is on my to do list · what are my tasks · what do i have to do today · list my tasks | today's and overdue tasks (`find-tasks-by-date`) |
| what are my tasks this week · what do i have to do this week | the next seven days (`find-tasks-by-date`) |
| search my tasks for WORDS · is WORDS on my list · do i have a task about WORDS | finds tasks (`find-tasks`) |
| mark the task THAT as done · tick THAT off my list | completes it (`complete-tasks`) |
| mark the task THAT as not done | reopens it (`uncomplete-tasks`) |

Tool and parameter names were read from the server's source at github.com/Doist/todoist-mcp on 18 Dec 2026, not from a live connection. Tested by `etc/test/mcp_todoist.txt` against `etc/test/mcp/todoist.json`.
