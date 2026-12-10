# whoru (copied into Dokimion)

These three modules are Dokimion's copy of the login/session library **whoru**, by greatbit,
licensed under the Apache License 2.0 (see [LICENSE](LICENSE)).

| Module here | Original artifact | Used for |
|---|---|---|
| `whoru/auth` (`com.testquack:whoru-auth`) | `ru.greatbit.whoru:auth:1.9` | `Session`, `AuthProvider`, `SessionProvider`, cookie helpers |
| `whoru/jaxrsws-auth` (`com.testquack:whoru-jaxrs-ws-auth`) | `ru.greatbit.whoru:jaxrs-ws-auth:1.9` | `@Authenticable`, `WhoruSecurityContext` |
| `whoru/hazelcast-session-provider` (`com.testquack:whoru-hazelcast-session-provider`) | `ru.greatbit.whoru:hazelcast-session-provider:1.9` | sessions stored in Hazelcast |

**Source:** github.com/greatbit/whoru, tag `whoru-all-1.9` (commit `983548b`). The other whoru
modules (cognito, jira, rest-example) are not used by Dokimion and were not copied.

**Why it is here:** whoru 1.9 is built on `javax.servlet`, `javax.ws.rs` and `javax.xml.bind`, and has
no Jakarta EE release. Dokimion moved to Spring 6 / Jakarta EE 10, so it needs a jakarta build.

**Changes from 1.9:**
- `javax.servlet`, `javax.ws.rs` and `javax.xml.bind` imports renamed to their `jakarta.*` packages.
- Built by Dokimion's Maven reactor: the poms use Dokimion's parent and dependency versions, and the
  JAXB code generation uses the jakarta toolchain (`org.jvnet.jaxb:jaxb-maven-plugin` 4.x) with the
  jakarta binding namespace in the `.xsd`/`.xjb` files.
- The Java package names (`ru.greatbit.whoru.*`) are unchanged, so Dokimion's code did not change.
- The test resources (no tests) were not copied.
