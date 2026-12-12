# Security policy

**Open a public issue.** Full technical detail is expected and wanted, including
the attack path, the reachable code, and why the control that should prevent it
does not. A fix needs the mechanism, not a summary. A public record also means
the next reviewer can see what was considered, what was rejected, and why,
instead of rediscovering it.

Report what is broken, with `file:line`, the quoted code, and a concrete
scenario. Do not soften the finding and do not file it as a question. Label it
`security` plus the severity you judge, and say plainly what you could not
establish.

There is no embargo and no private channel. RefineID is pre-release and
single-maintainer; coordinated disclosure buys nothing that a public issue does
not, and the delay costs the project the other fixes in the queue.

## This repository delegates to JCA and platform card stacks

RefineID-Java delegates smartcard access through the Java Cryptography
Architecture (`SunPKCS11`, `SunMSCAPI`) to the platform's card stack and
handles PIN 2 in memory for signing jobs. Findings here are usually about
credential custody, zeroization, signature validation, or provider
integration boundaries. Report them against the boundary: what is copied,
who owns the copy, and when it is cleared.

## Never in a report, public or otherwise

A real PIN, PUK, CAN, candidate PIN length, private key, full personal
certificate, personal identity code, or unredacted event log. Those values
identify a real person, and nothing published on the internet can be
unpublished. Sanitized status words and structural descriptions carry all the
information a fix needs.

Never commit test PINs, card numbers, or card secrets.
