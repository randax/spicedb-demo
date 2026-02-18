# Fallback Plan (If Live Demo Fails)

## Goal
Keep the talk educational and credible even if live infrastructure fails.

## Trigger Conditions

Switch to fallback mode if any of these happen for >60 seconds:

- Playground fails to load or apply schema.
- Permission checks are timing out.
- Login/session repeatedly fails.
- Graph visualization breaks.

## Fallback Flow (8-10 min)

1. Use hidden appendix slides in `slides.md`.
2. Walk through pre-captured screenshots from:
   - schema editor
   - relationship list / graph
   - permission denied page
   - debug panel
3. Explain one complete path example:
   - user -> team -> repository permission.
4. Explain one denial example:
   - missing relationship path and resulting denied check.
5. Explain one OWASP mistake and mitigation using centralized checks.

## Narration Strategy

- Be explicit: "I’ll switch to a deterministic fallback so we can still inspect the model."
- Emphasize modeling logic over UI interaction.
- Keep confidence by anchoring to repo files and known schema snippets.

## Post-Talk Follow-Up

- Share repo + `presentation/` folder.
- Offer optional live rerun recording later.
