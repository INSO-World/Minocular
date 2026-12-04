# CONTEXT — binocular-mcp

Maps MCP protocol vocabulary onto the glossary
([`../../CONTEXT.md`](../../CONTEXT.md)); introduces no domain terms.

- **server**: this adapter. **client**: the agent host (Claude Desktop, an IDE agent) —
  a client is not a Reader; the calls carry a Reader's token.
- **tool**: a callable operation. M1b ships one: executing the shared query contract
  (final name decided with the schema; ADR 0003).
- **resource**: a readable reference. M1b ships one: the query contract itself (SDL).
- A Reader's access token rides the MCP session; authentication happens at the HTTP layer
  (ADR 0004), never inside tool logic.

_Avoid_: endpoint, function (say tool); never a Binocular noun for an MCP term.
