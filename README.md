# Thunder Lock Engine

Lock-screen clock engine for Thunder A17, ported from
[XMorphClock](https://github.com/Mahmud0808/XMorphClock) (drdisagree). Same engine, faces, signals and
adapters; only the Xposed layer is gone. Nothing is hooked at runtime: the ROM's smali calls the static
entry points in `com.thunder.lock.ThunderLock`, which fire the same `hookAfter` handlers the original registered.

**License: GPL-3.0** (XMorphClock is GPLv3). Keep this repo public, keep LICENSE and credit drdisagree/XMorphClock.

## Build / install
Actions -> "Build engine dex" -> download `thunder-lock-engine-dex` (`classes.dex`). Add it as the next free
`classesN.dex` in `framework.jar` (same as the glass engine). R8 keeps only `com.thunder.lock.ThunderLock`
public; everything else (and Kotlin) is repackaged into `com.thunder.lock.internal.r`.
> Not compiled or tested yet: first CI run will show compile errors to fix.

## What changed vs XMorphClock
- `host/hook/HookBus`: replaces libxposed. `hookAfter` / `intercept` register a handler under `<class>#<method>`.
- No remote prefs: all values come from the Thunder Lock Styles provider (`content://com.thunder.lockstyles.prefs`, class
  `RemotePrefsProvider`) and are read in `ModulePrefs.pull`; the app pings `.../changed` when a value changes.
  Files (user fonts, images, wallpaper frames) come from the same provider via `ModuleFiles`.
- Bundled fonts are NOT app resources: they are read from the ROM folder `/system/product/fonts/ThunderClock`
  (`ThunderFonts`: matched by name, ignoring case/punctuation/suffix; default clock font = `morph_roboto_flex` or
  `roboto_flex`). A missing font logs `Bundled font "x" not found` (tag ThunderLock) and falls back to the system font.
- Phrases (`string/data_*`, `fuzzy_*`, `words_*`) are looked up BY NAME in Thunder Lock Styles (`com.thunder.lockstyles`).
- Faces are the 86 JSON presets in the Thunder Lock Styles assets (`clock_faces`), read through its package context.
- Home clock widget: `com.thunder.lockstyles.data.source.HomeClockWidgetProvider` (Thunder Lock Styles).
- Dropped: Compose UI, launcher module, Smartspacer card (slot stays empty), app-side stores/workers.
  They live in Thunder Lock Styles.

## Smali hooks
All of the hooks below are already applied to the A17 ROM files in `LockHooks_smali.zip` (generated with a patcher, see
`apply.sh` in that zip). This table is the reference for what each call is and for hooking other ROMs.
`KeyguardClockSwitch` does not exist on A17, so that row is not used. `android.view.View#setVisibility` runs in every
process: `ThunderLock.aroundInt` is a single volatile read until the engine is running (only SystemUI starts it).
Engine class: `Lcom/thunder/lock/ThunderLock;`. Wrap every call so SystemUI never crashes without the dex:
```
:t_s
const-string v0, "<KEY>"
invoke-static {v0, p0}, Lcom/thunder/lock/ThunderLock;->after(Ljava/lang/String;Ljava/lang/Object;)V
:t_e
.catchall {:t_s .. :t_e} :t_c
goto :t_d
:t_c
move-exception v0
:t_d
```
Variants: `after(String,Object,Object)`, `(…,Object,Object)`+1 more, up to 3 args; `afterResult(String,Object,Object)`
before `return-object`; `around(String,Object,Object[]) Z`; `aroundInt(String,Object,I) I`.
"After" means before every `return-void` of the method. Primitive args (float/boolean) must be boxed
(`Float.valueOf`). Instance `this` is `p0`. Smali files needed per hook are in brackets.

### Phase 1: clock (must)
| Key | Call | Smali file |
|---|---|---|
| `com.android.systemui.statusbar.StatusBarStateControllerImpl#setDozeAmountInternal` | `after(key,p0)` after the `mDozeAmount` iput | StatusBarStateControllerImpl (have) |
| `com.android.systemui.keyguard.ui.binder.KeyguardClockViewBinder#addClockViews` | `after(key,p0,p1)` p1 = clock controller | KeyguardClockViewBinder (have) |
| `…KeyguardClockViewBinder#cleanupClockViews` | `after(key,p0)` | same |
| `com.android.systemui.keyguard.ui.view.layout.sections.ClockSection#applyConstraints` | `after(key,p0,p1)` p1 = ConstraintSet | ClockSection |
| `com.android.systemui.keyguard.ui.viewmodel.KeyguardClockViewModel#<init>` | `after(key,p0)` end of every constructor | KeyguardClockViewModel |
| `com.android.systemui.keyguard.data.repository.KeyguardTransitionRepositoryImpl#emitTransition` | `after(key,p0,p1)` p1 = TransitionStep | KeyguardTransitionRepositoryImpl |
| `com.android.keyguard.KeyguardClockSwitch#onFinishInflate`, `#updateClockViews`, `#animateClockChange`, `#setClock`, `#setClockPlugin` | `after(key,p0)` | KeyguardClockSwitch (legacy layout) |
| `com.android.systemui.statusbar.lockscreen.LockscreenSmartspaceController#buildAndConnectView` / `#buildAndConnectDateView` / `#buildAndConnectWeatherView` / `#buildView` | `afterResult(key,p0,v)` | LockscreenSmartspaceController |
| `com.android.systemui.keyguard.ui.composable.elements.LockscreenElementFactoryImpl#LockscreenElement` | `around(key,p0,Object[] all params)`; if true `return-void` | LockscreenElementFactoryImpl (only if scene container/Compose lockscreen is on) |
| `android.view.View#setVisibility` | `p1 = aroundInt(key,p0,p1)` at method start (keeps stock smartspace hidden) | framework View (optional) |

### Phase 2 (later)
| Key | Call | Smali file |
|---|---|---|
| `com.android.systemui.statusbar.NotificationListener#onListenerConnected` / `#onNotificationPosted` / `#onNotificationRemoved` | `after(key,p0)` | NotificationListener |
| `com.android.systemui.statusbar.phone.ScrimController#<init>` | `after(key,p0)` | ScrimController |
| `com.android.systemui.scrim.ScrimView#setViewAlpha` | `after(key,p0,Float)` | ScrimView |
| `com.android.systemui.statusbar.LightRevealScrim#setRevealAmount` / `#setAlpha` / `#setVisibility` | `after(key,p0)` | LightRevealScrim |
| `com.android.systemui.keyguard.KeyguardUnlockAnimationController#setSurfaceBehindAppearAmount` | `after(key,p0,Float)` | KeyguardUnlockAnimationController |
| `com.android.systemui.keyguard.ui.binder.KeyguardSurfaceBehindParamsApplier#applyToSurfaceBehind` | `after(key,p0)` | KeyguardSurfaceBehindParamsApplier |

### Phase 3 (wallpaper / depth / home)
| Key | Call | Smali file |
|---|---|---|
| `com.android.systemui.wallpapers.ImageWallpaper$CanvasEngine#drawFrameOnCanvas` | `after(key,p0,p1)` p1 = Bitmap | ImageWallpaper$CanvasEngine |
| `android.service.wallpaper.WallpaperService$Engine#doOffsetsChanged` / `#setZoom` | `after(key,p0[,Float])` | framework WallpaperService$Engine |
| `android.app.WallpaperManager#setWallpaperZoomOut` | `after(key,p0,p1,Float)` | framework WallpaperManager |

Hooks missing from the ROM only disable the matching adapter; the status report (`HookReporter`) lists which keys fired.

## Debug log and kill switch
`ThunderLog` writes `engine.log` (never throws, capped at 400 KB) in every process that reaches the engine. Each line has
`[pid/process]`. Read it from recovery:
- `/data/system/thunder_lock/engine.log` (system_server, early boot)
- `/data/user/0/com.android.systemui/files/thunder_lock/engine.log` (SystemUI)
- `/data/misc/thunder_lock/engine.log` (other processes)

What it logs: `ThunderLock loaded` (the class was loaded in that process), the first hit of every hook key, engine start /
failure with the stack trace, and one `step ok/FAILED` line per installer. If the file never appears the crash happens
before the engine runs (dex or smali problem, not engine logic).

Kill switch: create an empty file named `disable` in `/data/system/thunder_lock/`, `/data/misc/thunder_lock/` or the SystemUI
folder above; the engine then does nothing in that process.

## Dex must contain only com.thunder.lock.*

The dex is dropped into framework.jar, so any class that is not renamed would shadow the copy
SystemUI (or any app) has. v4 bundled androidx and SystemUI crash-looped with
`NoSuchMethodError: checkCompatWrapper` (androidx.core.app.CoreComponentFactory).

So the engine has **no dependencies** (like ThunderGlassEngine). The few androidx.core helpers it
used live in `com.thunder.lock.compat`. Lyricon / SuperLyric bridges are stubs for now; lyrics
fall back to pinned and online sources. To bring them back, vendor their sources under
`com.thunder.lock` (never as a library dependency).

CI "Gate" fails the build if any class is left outside `com.thunder.lock`. Never flash a dex from
a run where the gate failed.
