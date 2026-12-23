# retroid-client

Shared protocol constants, client services and the protocol specs (docs/) of Retroid Tools' integrations. Public
repository: nothing about devices, networks, accounts or other apps' unfixed weaknesses goes into it or its issues.

## Open work

GitHub issues of d3adb5/retroid-client: `gh issue list -R d3adb5/retroid-client --label P1` (then P2, P3).

Labels: `complexity:C1`-`C4` picks the implementing model (C1 Haiku 5.5, C2 Sonnet 5.6, C3 Opus 5.6, C4 Fable 5.2); `P1`-`P3`;
`type:*`. A separate Fable 5.2 agent reviews each result against the issue's Acceptance and may add fixes as new commits.
`needs-mockup`: a visible change needs a mockup approved by the user before code (controller-first, animated,
customizable where it fits). `needs-device`: a smoke check on a handheld. `needs-user-decision`: wait for the answer.
`upstream-sensitive`: own files, smallest hook. Read "Depends on" first; one issue per agent and worktree. New findings
become issues with the same body sections (Problem, Evidence, Proposal, Acceptance, How to work on this, Depends on);
no handoff or "next session" files, and no private details (devices, networks, accounts) in issues.

Wire formats are public: a change keeps older peers working (versions inside each message, capability tokens in
docs/CAPABILITIES.md) and updates the spec, CONTRACTS.md and the tests in the same commit.
