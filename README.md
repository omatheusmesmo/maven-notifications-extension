# mvn-ding

Desktop notifications with sound when a Maven build ends. `mvn-ding` is a local Maven core extension: it observes the build in memory and sends a notification after Maven finishes.

## Requirements

- Java 17 or later.
- Maven 3.10 or later. The CI also checks Maven 4.0.0-rc-7.
- A desktop notification service. Linux uses `notify-send`; macOS uses `osascript`; Windows uses PowerShell toast notifications.

## Install

### Recommended: Maven `lib/ext`

Download the `mvn-ding` jar and its runtime dependencies from a release, then place them in Maven's `lib/ext` directory. Maven loads extensions there with about 12 ms median startup overhead in our CI benchmark. The jar is not shaded, so include its runtime dependencies too.

### Per project: `.mvn/extensions.xml`

Add this to the project (or multi-module root):

```xml
<extensions>
  <extension>
    <groupId>dev.omatheusmesmo</groupId>
    <artifactId>mvn-ding</artifactId>
    <version>0.1.0</version>
  </extension>
</extensions>
```

Maven resolves the artifact and dependencies. This method has higher startup overhead: approximately 130–190 ms median in our Maven 3.10 CI benchmark. It also requires repository access the first time Maven resolves the extension.

### Manual or command-line installation

Download a release jar and its runtime dependencies, then copy them into Maven's `lib/ext`:

```sh
cp mvn-ding-0.1.0.jar "$MAVEN_HOME/lib/ext/"
cp dependency-*.jar "$MAVEN_HOME/lib/ext/"
```

For a one-off test, use a temporary Maven home with the same files under `lib/ext`, then run Maven with that installation's `bin/mvn`. Do not put the extension jar alone in `lib/ext`; Maven core extensions need their runtime dependencies available there.

## Configuration

Create `.mvn/ding.properties` in the project root. Settings are resolved in this order: Maven user properties (`-Dding.*`), environment variables, then this file.

```properties
ding.mode=auto
ding.sound=on
ding.slow-build-threshold=PT2M
ding.agents.codex=desktop-off
```

| Setting | Values | Default | Environment variable |
| --- | --- | --- | --- |
| `ding.mode` | `auto`, `on`, `off` | `auto` | `MVN_DING_MODE` |
| `ding.sound` | `on`, `off` | `on` | `MVN_DING_SOUND` |
| `ding.slow-build-threshold` | Positive ISO-8601 duration, such as `PT2M` | Disabled | `MVN_DING_SLOW_BUILD_THRESHOLD` |

In `auto` mode, builds outside a detected agent receive desktop notifications and sounds. Detected agents default to `desktop-off`: only failure and slow-build terminal lines are printed. Configure an agent with `ding.agents.<name>` using `on`, `off`, or `desktop-off`. `on` enables desktop notifications; `off` suppresses all output; `desktop-off` suppresses desktop delivery while retaining terminal messages for failures and slow builds. `ding.mode=on` and `ding.mode=off` override agent policy.

Recognized agent names and markers include: `kilo` (`KILO`, `KILOCODE_VERSION`), `claude-code` (`CLAUDECODE`, `CLAUDE_CODE_ENTRYPOINT`), `opencode` (`OPENCODE`, `OPENCODE_SESSION_ID`), `codex` (`CODEX_THREAD_ID`, `CODEX_SESSION_ID`, `CODEX_CI`), `cursor` (`CURSOR_AGENT`, `CURSOR_CONVERSATION_ID`), `gemini-cli` (`GEMINI_CLI`), and `copilot-cli` (`COPILOT_CLI`). Generic `AI_AGENT` and `AGENT` markers are also recognized when their value names a supported agent.

## What notifications look like

The title and body are the same across platforms. The desktop decides the popup's shape, placement, timeout, and whether it groups notifications. These examples show the text sent to each system, not fixed screenshots of a particular theme.

| Result | Linux (notify-send) | macOS (Notification Center) | Windows (toast) |
| --- | --- | --- | --- |
| Success | `✅ shop · Build succeeded`<br>`12.5s` | `✅ shop · Build succeeded`<br>`12.5s` | `✅ shop · Build succeeded`<br>`12.5s` |
| Failure | `❌ shop · Build failed`<br>`core: tests failed (surefire:test)`<br>`after 12.5s · 3 modules` | `❌ shop · Build failed`<br>`core: tests failed (surefire:test)`<br>`after 12.5s · 3 modules` | `❌ shop · Build failed`<br>`core: tests failed (surefire:test)`<br>`after 12.5s · 3 modules` |
| Slow success | `🐢 shop · Slow build`<br>`12.5s (limit 10.0s) · 2 modules` | `🐢 shop · Slow build`<br>`12.5s (limit 10.0s) · 2 modules` | `🐢 shop · Slow build`<br>`12.5s (limit 10.0s) · 2 modules` |

On Linux, the icon is selected from the desktop theme when available, with a bundled icon fallback. macOS does not allow the extension to set a notification icon. Windows uses the application's toast presentation. Native rendering varies with the desktop theme and notification settings.

Each result has a distinct sound: completion, error, and warning. The system sound theme is preferred, followed by bundled sounds. Some Linux notification daemons do not play sounds themselves; in that case the extension invokes an available sound player directly.

## Behavior and limitations

- Build events are summarized in memory. The extension does not make network requests itself; Maven may access repositories to resolve extensions and ordinary project dependencies.
- CI measures Maven 3.10 extension loading at about 130–190 ms median through `.mvn/extensions.xml` and about 12 ms through `lib/ext`. Shared runner variance is high.
- On macOS, notifications cannot set an icon. Linux icon detection checks common theme locations. Windows toast delivery is launched without waiting; macOS and Windows are covered by fake-runner tests, while end-to-end notification tests run on Linux.
- `-q` hides the terminal line. mvnd is not tested.
- A runtime too old for the extension's Java baseline may load Maven without loading the extension, with no explicit warning.

## License

Apache-2.0. See [LICENSE](LICENSE).
