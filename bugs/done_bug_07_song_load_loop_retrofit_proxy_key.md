# bug_07: Song library stays in Loading and retries forever

## Symptom
On launch with a configured backend URL, the library shows "Loading songs…"
forever. Logcat shows the song request being cancelled and restarted every few
dozen milliseconds, with a burst of socket attempts in OkHttp.

## Root cause
`MainActivity` keyed the song-loading effect with the Retrofit service proxy:

```kotlin
LaunchedEffect(api) { ... }
```

Retrofit creates `KaraokeApi` with `Proxy.newProxyInstance`. Its invocation
handler handles `Object.equals` by invoking the method on the handler instance,
so the proxy is not equal to itself (`api.equals(api)` is false). Compose treats
the effect key as changed on every recomposition, cancels the in-flight
`listSongs()` call, and starts a new effect. The cancelled call is also caught
by `catch (e: Exception)` and turned into an error state, which triggers another
recomposition and keeps the loop going.

## Fix
- Key the effect by `baseUrl` (a stable `String?`) instead of the Retrofit proxy.
- Rethrow `CancellationException` instead of treating cancellation as a load
  error.
