# Gmail

- **Maintained by:** Official, run by Google
- **Server:** https://gmailmcp.googleapis.com/mcp/v1self
- **Say:** `connect gmail`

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

       {"gmail": {"client_id": "YOUR-ID", "client_secret": "YOUR-SECRET"}}

3. Say `connect gmail`, sign in to Google in the browser that opens, then say `done`.

While the Google project is in testing, Google may ask you to sign in again every few days.

## Shortcuts

Gmail answers the **mail** role, so these work without naming it. `THAT` is "that", "the first", "the second" and so on, after a search.

| Say | Does |
|---|---|
| do i have any new email · check my inbox · any new mail | lists unread mail in the inbox (`search_threads`) |
| do i have any email from RUTH · has RUTH sent me an email | lists mail from her (`search_threads`) |
| search my email for WORDS · find the email about WORDS | searches (`search_threads`) |
| read THAT email · what does THAT email say | reads a thread (`get_thread`) |
| email RUTH saying WORDS · send an email to RUTH saying WORDS | sends, after reading it back (`send_message`) |
| email RUTH about SUBJECT saying WORDS | the same, with a subject |
| draft an email to RUTH saying WORDS | saves a draft (`create_draft`) |
| delete THAT email · bin THAT email | moves it to the bin, after asking (`trash_thread`) |
| archive THAT email | takes it out of the inbox (`unlabel_thread`) |
| mark THAT email as read / as unread | (`unlabel_thread`, `label_thread`) |
| star THAT email · unstar THAT email | (`label_thread`, `unlabel_thread`) |
| what email labels do i have | lists labels (`list_labels`) |

Names are turned into addresses from `mcp/contacts.json` in the writable folder, e.g. `{"ruth": "ruth@example.com"}`.

Tool and parameter names were checked against the Gmail connector's live tool list on 19 Dec 2026. Tested by `etc/test/mcp_gmail.txt` against `etc/test/mcp/gmail.json`.
