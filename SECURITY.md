# Security policy

## Supported versions

Note to Self is in early development and has no stable release yet. Security fixes are made on the `main` branch and included in the next release.

| Version | Supported |
| --- | --- |
| Latest release (once published) | Yes |
| `main` branch | Yes |
| Older releases | No |

## Security model

Knowing what the mod does and does not do helps when judging whether something is a vulnerability:

- **Client-side only.** The mod runs only in the player's own game client. It has no server component and registers no network payloads.
- **No network access.** The mod makes no network connections of any kind: no telemetry, update checks, sync or downloads. Any code path that opens a network connection is a bug and should be reported.
- **Local files only.** The mod reads and writes its own human-readable JSON files inside the Minecraft game directory. It must never read or write outside its own data folder.
- **Untrusted input.** Saved files may be hand-edited, corrupted or written by an older or newer version. Item, tag, dimension and biome IDs come from whatever mods are installed. All of this is treated as untrusted data and must never crash the game or cause data loss.
- **No code execution.** Notes and reminders are plain text. Nothing the player types, and nothing in a saved file, is ever executed or interpreted as code or formatting commands.

## What counts as a vulnerability

Examples of issues to report privately:

- A crafted save file or note that makes the game crash, hang, or run code.
- Reading or writing files outside the mod's data folder (for example through path traversal in a world or server name).
- Any network activity by the mod.
- Data from one world or server becoming visible in another in a way that leaks information.

Ordinary bugs, crashes caused by other mods, and feature requests should go to the public [issue tracker](https://github.com/Pickering-Cloud/minecraft_note-to-self/issues) instead.

## Reporting a vulnerability

Please **do not** open a public issue for a security problem.

Report it privately through GitHub:

1. Go to the repository's **Security** tab.
2. Choose **Report a vulnerability**.
3. Describe the issue, the affected version, and steps to reproduce it. Include any files needed to trigger it, with personal information removed.

You should receive an acknowledgement within 7 days. Once the issue is confirmed, a fix will be prepared and released, and you will be credited in the changelog unless you prefer not to be.

This is a hobby project maintained in spare time, so there is no bug bounty.
