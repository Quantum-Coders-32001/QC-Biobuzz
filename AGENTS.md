# AGENTS.md — FTC Team 32001 "Quantum Coders" · BIOBUZZ (2026-27)

Read this whole file before touching code. It is the project's source of truth for the game, the stack,
the conventions and the open questions. Research snapshot: **2026-12-20**, built from the BIOBUZZ
Competition Manual at **TU14** (published 2026-12-17; indexed sections: §10/§12/§13 at TU14, §11 at TU13,
§9 at TU06), the combined Team Update document TU00-TU14, the **FIRST Field Guides** (Initial Assembly +
Event Field Setup, V1.0), the official Q&A (board `2027@a934d0555ae8`, 72 answered items), and third-party
material. Code facts were read from the working tree on 2026-12-20. The manual changes every Thursday, so
rule numbers and numbers in general can move. Re-verify anything that matters before building on it.
**Every TU change that touches this project is logged in §9** - read that before you trust any rule number below.

Evidence tags used below:
- **[MANUAL]** read directly from the official manual text
- **[TU]** from a Team Update
- **[GUIDE]** from the FIRST Field Guides (setup/calibration reality - the manual does not repeat it)
- **[3P]** third-party source (GitHub sims, guides). Plausible, not authoritative.
- **[CODE]** read from this repository's working tree
- **[INFERRED]** my reasoning from the above. Challenge it.
- **[TODO]** unknown. Must be measured or looked up. Never guess a value.

---

## 0. Rules for the agent

1. **Do not invent.** No made-up APIs, rule numbers, dimensions, field coordinates, AprilTag IDs or hardware
   constants. If it is not here or in docs you actually fetched, write "unknown" and add a `TODO(measure)`.
   Also ask the user for that quantity - never silently pick a placeholder.
2. **Your training data is stale for this project.** BIOBUZZ kicked off in Aug 2026. SolversLib 0.3.6,
   Pedro Pathing 3 and Pedro Ivy 1.1.1 changed APIs (see §3). Do not code from recollection. Read the docs:
   `https://docs.seattlesolvers.com` (append `.md` to any page, index at `/llms.txt`), the javadocs at
   `https://repo.dairy.foundation/javadoc/releases/org/solverslib/core/latest`, and
   `https://pedropathing.com/docs/pathing` / `https://pedropathing.com/docs/ivy`.
3. **Be blunt.** The user wants a strict reviewer, not a cheerleader. If a design, constant, plan or the
   user's own idea is weak, say so, say why, and propose the fix. Agree only when the user is actually right.
   Never pad.
4. **"Done" means demonstrated.** Paste the passing test output, or provide an OpMode with explicit
   pass/fail criteria. If you could not run something (no robot, no SDK, not tested), label it
   **UNVERIFIED**. Do not say it works. The user will keep testing until they declare it bulletproof, so do
   not declare it for them.
5. **Destructive actions need permission.** Never delete, overwrite, move, `rm -rf`, `git reset --hard`,
   force-push, or drop branches without asking first and waiting for a yes. Prefer a new branch over
   editing in place.
6. **Small, reviewable diffs.** One concern per commit. Do not refactor unrelated code. Keep the build green.
7. **Platform:** the user's machine may be Windows or Linux. Prefer cross-platform commands and say which
   shell you assume. This repo is currently developed on macOS (zsh).
8. **The robot exists and is being tested on, but the repository is not trustworthy about measurements.**
   Values in code may be guesses, copied from an old robot, or stale duplicates (§5). Unless there is a
   measurement record, keep them flagged `TODO(measure)` / `TODO(verify)`. Prefer work that can be proven
   off-robot (pure math, simulation, tests), but there are currently no tests (§6).
9. **ALWAYS use the FTC MCP. For everything, before you answer.** This is not optional and it is not a
   fallback for when you are unsure: it is the first thing you call for any question about the game, the
   manual, a rule number or rule text, a Team Update, an official Q&A answer, or an API in Pedro Pathing /
   Ivy / SolversLib / Marrow / CTRL ALT FTC. The whole point is that model memory is stale (§0.2) and rules
   renumber (TU00) - a confident-sounding answer from recollection is a defect, not a shortcut.
   - Rules and rule numbers: `search_rules`, then `get_rule` for the full current text of one rule.
   - Library APIs and examples: `search_docs` with the right `library` (`pedro` / `ivy` / `solverslib` /
     `marrow` / `ctrlaltftc` / `limelight`), then `get_doc` for the full chunk. Never write an import
     against a guessed API.
   - **Field guides as of 2026-12-20:** the `FIRST Field Guides` source is indexed (kind `field_guides`,
     version `fg-36213a65ec54`, V1.0, 194 items) - the **Initial Field Element Assembly Guide** in
     `section: "initial"` and the **Event Field Setup Guide** in `section: "event"`. They share the rules
     FTS index, so query them with `search_rules`, usually with the section filter. Their chunks are
     **heading-based and have no rule IDs**, so `get_rule` returns nothing for them, and there is no
     `get_doc` path either: **snippets are all you get.** Ask several differently-worded questions to walk
     a snippet window along the text - a single query truncates with "...". These guides carry facts the
     manual does not (HIVE calibration, starting CELL state); see §2.7.
   - Team Updates: `search_changes` / `recent_changes` (changelog only - never treat it as current rule
     text). **The MCP changelog index is incomplete**: it had no entries for TU11 or TU13 and only partial
     entries for other TUs. If a TU has no entry, say "not captured in the indexed changelog", do not
     conclude the TU was empty.
   - Q&A: `search_qa`, then `get_qa` for the official answer before quoting it.
   - `sync_status` tells you which manual/TU/Q&A versions are actually indexed. Run it when a result looks
     stale or empty, and say which version you answered against.
   - Quote what the MCP returned and cite it. If it returns nothing, the answer is "not found in the
     index", followed by what you would need to look up - **never** a substitute from memory, and never an
     invented rule number, dimension, tag ID or API. Say "I could not verify this" out loud.
   - Scope, honestly: the MCP indexes FTC rules, TUs, Q&A and third-party library docs. It does not contain
     this repository, our code, or gradle/dependency versions. Those still require reading the actual file.
     "Use the MCP for everything" means for every external FTC fact, not as a replacement for reading code.

---

## 1. Team and project state

- Team **32001 Quantum Coders**; GitHub org `Quantum-Coders-32001`. The team has a website and Discord
  GitHub notifications.
- Language/tooling: Java, Android Studio, Sloth hot-reload, Slothboard (Dairy Foundation FTC Dashboard
  fork), FTC Dashboard. Gradle wrapper 9.1.0, Android Gradle Plugin 8.13.2. Compile target is **Java 8**
  (`sourceCompatibility` / `targetCompatibility` `JavaVersion.VERSION_1_8` in `build.common.gradle` and
  `FtcRobotController/build.gradle`); builds currently run on Android Studio's bundled JBR (JDK 25.0.4
  observed 2026-12-20) with obsolete-source/target warnings.
- Previous season (DECODE 2025-26): mecanum, PedroPathing, turret, flywheel shooter, hood regression,
  Limelight fine-aim. Results were mixed (old repo "Quantum-Coders-V2"). Do not copy its architecture.
- Coding assistant setup: opencode (model varies). Context is finite and the model can be wrong, so keep
  steps small, read files rather than recalling them, and run things.
- **Current working tree (2026-12-20).** Mecanum robot with a **single-motor encoder turret** and a flywheel
  launcher. One teleop: `teleop/RedTeleop`, which extends the abstract OpMode base `subsystems/robot` and
  owns drive, turret auto-aim, flywheel control, gate, transfer/intake and two flower servos. **There are
  no AUTO OpModes in the working tree**: the autos present in `HEAD` (`autos/TwoTip`, `TwoTipWithGarden`,
  `misery`, `park1`, `park2`) plus `subsystems/ivyCommands.java` and `teleop/dtTest.java` are staged as
  deleted in the working tree (not committed at snapshot time). There is no Limelight/vision code in the
  working tree, no hood code and no `roll` motor in `robot.java`. Tuners: `ShooterTunerV2`, `TurretTuner`,
  `distanceShooterTuner`, `miserful_servo_tuner`. Subsystem helpers: `subsystems/Turret`,
  `subsystems/TurretConfig`, `subsystems/PinpointUtil`, `subsystems/looptimes`, `subsystems/robot`.
  `config/RobotConstants.java` still exists but **most of it is not read by the current code** - §5 lists
  what is live and what is stale.
- **Build status 2026-12-20:** `./gradlew :TeamCode:assembleDebug :TeamCode:testDebugUnitTest --console=plain`
  -> `BUILD SUCCESSFUL`. `testDebugUnitTest` is `NO-SOURCE`: there is **no `TeamCode/src/test` directory and
  no unit tests**. There is no simulation. Passing the build proves compilation only, not behaviour.
- **What is verified vs not:** commits from 2026-12-01..12-18 reference robot testing / LM2 (league meet),
  so the robot has been run. The teleop/turret were rewritten 2026-12-13..12-20; commit `6799ef5` says the
  turret is "NOT TESTED", and later commits (through 2026-12-20) continue changing teleop, gate positions
  and tuners. Do not assume any value in `TurretConfig`, `RedTeleop` or `robot.java` is measured - there is
  no measurement record in the repo. §5 and §8 mark what to verify.
- Driver-side facts that affect code: the game has a **30 s AUTO, an 8 s no-movement transition, a 2:00 TELEOP**
  (§2.2) and code revisions do not require robot re-inspection [MANUAL §3.3.2 Re-Inspection lists
  "revision of ROBOT code" as an exception; the old citation "I303.D" does not resolve in the current manual].

---

## 2. BIOBUZZ game reference

### 2.1 One-paragraph summary
Two alliances of two robots. Robots collect **POLLEN** (small yellow balls) and **NECTAR** (larger, alliance-colored
balls), **LAUNCH** them into their alliance's **HIVE** (a bi-stable seesaw at field center) to cause **HIVE TIPS**,
place them into **FLOWERS** on the walls, and stash them in **GARDENS** in corners. Each tip unlocks more NECTAR.
In the last minute, FLOWER ownership (top-most own-color NECTAR) decides who scores for everything inside it.
Park in your LOADING ZONE at the end. **The launcher is the season.** [MANUAL; framing from 3P]

### 2.2 Match timeline [MANUAL §10.1, §10.4, Table 9-1]
| Phase | Length | Notes |
|---|---|---|
| AUTO | 30 s | No driver input. Select an AUTO OpMode **with the 30 s timer enabled** (G305). |
| Transition | 8 s | **No powered movement of the robot or any mechanism** (G403). Do not press INIT on a TELEOP OpMode if INIT twitches actuators; wait for TELEOP. |
| TELEOP | 2:00 | Field clock counts down 2:00 to 0:00. |
| FLOWER unlock | 1:00 left | NECTAR may enter FLOWERS only in the last 60 s (G410). Humans may enter all remaining NECTAR at ≤60 s (G426). |
| End | 0:00 | Robots must be motionless after TELEOP ends until the Head Referee signals (G404). |

**Field timer and audio cues** [MANUAL Table 9-1, checked at TU08; field timer still described in §10 at TU14]. The
FIELD timer counts down from **2:30** at MATCH start, so "1:00 on the timer" means 60 s left in TELEOP. Cues, in
order: MATCH start "Cavalry Charge" · AUTO ends **buzzer x3 at 2:00** · transition 0:08→0:01 "Drivers, pick up your
controllers, 3-2-1" · TELEOP begins **3 bells at 2:00** · **FLOWER ownership unlocked 1:00 "chime"** (TU04) · final
20 s train whistle · 0:00 three-second buzzer · MATCH stopped foghorn. Audio cues are a courtesy, not official
markers; the visual FIELD timer is the authority. Nothing here replaces a software `MatchClock`.

Software implications: run your own match clock from TELEOP start (the robot cannot see the field timer);
zero all actuator outputs for the entire transition and at TELEOP end; make AUTO end cleanly at 30 s. Triple
penalty risk on stray motion: G403 (transition), G404 (after TELEOP), and 10.5 Scoring says achievements scored
before the MATCH, during the transition, or after 0:00 "may be subject to penalties".

### 2.3 Field [MANUAL §9]
- 144 in × 144 in, 36 soft foam tiles (24 × 24 × 0.59 in). Illustrations are ±1 in; the 3D CAD is the official geometry.
- Red alliance area is on the **left** from the audience view. Field columns A-C = red side, D-F = blue side (matters for
  AUTO interference, G402).
- ALLIANCE AREA ≈ 97 × 54 in. LOADING ZONE ≈ 23 × 11 in (corner, belongs to the adjacent alliance). GARDEN ≈ 23 × 2 in,
  in the corners, opposite corners for the two alliances.
- 1 HIVE structure at field center (frame holds the red HIVE and the blue HIVE), 4 FLOWERS attached to the perimeter walls.
- **Pedro frame [PEDRO DOCS - `Pedro-Pathing/Docs`, `public/docs/fieldcoordinates.png`, read 2026-11-02].**
  Pedro's BIOBUZZ field diagram labels the four corners **(0,0)**, **(141.5,0)**, **(0,141.5)**, **(141.5,141.5)**
  and puts the HIVE structure centre at **(70.75, 70.75)**. So the box Pedro works in is **141.5 x 141.5 in, not 144** -
  consistent with the 144 in tile grid minus a ~1.25 in perimeter wall on each side
  [INFERRED: 144 - 2 x 1.25 = 141.5. Confirm in the CAD before hardcoding].
  **+x is to the right, +y is up**; heading is CCW with **0 deg = +x, 90 deg = +y, 180 deg = -x, 270 deg = -y**.
  In that diagram the **red HIVE sits left of centre (low x)** and the **blue HIVE right of centre (high x)**, so
  **red side = x < 70.75, blue side = x > 70.75**. This is the assumption every pose in the code is built on.
- **Measured off that diagram, not dimensioned** [INFERRED, TODO(CAD)]: the red LOADING ZONE is a rectangle against the
  low-x wall at roughly **x 3-13, y 96-119** (the right shape for 11 in deep x 23 in long), and a thin red GARDEN strip
  sits in the low-x / low-y corner. Treat these as "roughly here", not as constants.
- **Still unverified:** which corner of the Pedro box corresponds to the manual's audience direction, and therefore
  whether red is x < 70.75 under *every* field setup. §8 item 3. **TODO.**
- **Poses currently in code [CODE]:** `TurretConfig` has `GOAL_X = 57.6, GOAL_Y = 71.5`, `RED_CELL_X = 57.6`,
  `BLUE_CELL_X = 84`, `CELL_HIGH_Y = 89.67`, `CELL_LOW_Y = 51.43`, `CELL_SWITCH_Y = 72`, `CELL_HYST = 2`.
  `RedTeleop` starts its follower at `(28.361274458963166, 9.144650849457541, heading 90 deg)`;
  `distanceShooterTuner` has a start pose `(5.8047194080080144, 132.66073466317803, heading 270 deg)`.
  None of these have a written measurement/CAD source in the repo. **TODO(verify provenance + legal G304 start).**
- Do not confuse the two frames: the manual's TILE columns A-F are a *setup* grid; Pedro is a continuous 141.5 in box.
  Nothing maps them automatically.

### 2.4 Scoring elements [MANUAL §9.8, §10.3.1]
- **POLLEN:** ≈ 2.8 in dia, yellow, 40 total. ≈ 0.055 lb [3P].
- **NECTAR:** ≈ 3.6 in dia, 8 red + 8 blue. ≈ 0.091 lb [3P].
- Gopher ResisDent polyethylene balls, **not perfectly spherical, sizes vary**. Design for variation.
- Staging: 4 POLLEN in each of 4 FLOWERS (16); 4 POLLEN in each GARDEN (8); **4 POLLEN preloaded per robot (16)**;
  3 NECTAR in each alliance's upward-facing CELL (6); 5 NECTAR in each ALLIANCE AREA (10).
- A robot must start the match contacting **exactly 4 preloaded POLLEN** (G304).

### 2.5 Point values [MANUAL Table 10-2, §10.5.5 at TU14]
| Achievement | AUTO | TELEOP |
|---|---|---|
| LEAVE (no longer touching the perimeter wall) | 3 | - |
| PARK (must move to be at least partially in your LOADING ZONE) | 5 | 5 |
| HIVE TIP | 20 | 20 |
| POLLEN/NECTAR left in upward-facing CELL at end | - | 2 each |
| Bottom NECTAR Bonus (FLOWER) | - | 5 |
| POLLEN/NECTAR in an **owned** FLOWER | - | 2 each |
| POLLEN/NECTAR in a GARDEN | - | 1 each |

Tips completed before TELEOP count as AUTO. Fouls: MINOR = 5 pts to opponent, MAJOR = 20 pts to opponent.

### 2.6 Ranking points [MANUAL Tables 10-2, 10-3; checked at TU14]
- WIN 3, TIE 1.
- **SWARM** 1 RP: combined LEAVE + PARK points ≥ **16**. [INFERRED arithmetic: if both robots LEAVE (6) and both PARK
  (10) that is exactly 16, so reliable AUTO leave + park or TELEOP park on both robots secures it.]
- **POLLINATOR 1** 1 RP: ≥ **4 tips**. **POLLINATOR 2** 1 RP: ≥ **7 tips**.
- Table 10-3 has columns for FIRST Championship / Regional Championships / All Other Events. At **TU14**, the
  Championship and Regional columns are still **TBA**; "all other events" has 16 points / 4 tips / 7 tips.

### 2.7 HIVE [MANUAL §9.6, §10.5.1, G409, G417]
- Frame ≈ 49.46 in wide × 38.95 in deep at the base; pivot axis ≈ **43.95 in** above the tiles.
- Each HIVE has two CELLS ≈ 18.8 in apart; it rotates on the pivot and is **bi-stable**: exactly one CELL faces up.
- CELL opening ≈ **20 in wide × 14 in tall × 12 in deep**. "Bottom of HIVE above TILES" was corrected to 30.6 in [TU01].
- A **TIP** = the HIVE moves from one stable state to the other (down CELL becomes up CELL) and the previously
  free damper contacts the frame. **Launching into the upward-facing CELL is the only legal way to cause a tip**
  (G417). Missing and hitting the outside of the CELL is not treated as strategic, but deliberate attempts are.
- Launching at the downward-facing CELL while the HIVE is moving may disrupt the tip. Pause launching so the
  tip is obvious.
- **Tip threshold: the manual never says, but the Event Field Setup Guide does.** [GUIDE: Event Field Setup
  Guide V1.0, §12 "Hive Calibration", read via MCP 2026-11-10]. Every HIVE is calibrated to tip at
  **two** element combinations (§12.3 table): **`[8] POLLEN + [0] NECTAR`** and **`[3] NECTAR + [3] POLLEN`**.
  §12.2 confirms the mass ordering: "`[3] Pollen + [3] Nectar` has less mass than `[8] Pollen`". Using the [3P]
  masses in §2.4 (~0.055 lb per POLLEN, ~0.091 lb per NECTAR) that is **≈ 0.44 lb ≈ 200 g** - which is where the
  third-party ~200 g placeholder came from, now with a primary source. §12.4 also requires that a calibrated HIVE
  does **not** tip at `[3] NECTAR + [2] POLLEN`.
  **Caveat, and it matters:** this is a **field-staff calibration spec, not a rule**. A HIVE outside its
  tolerance is an ARENA FAULT (Q&A #46, answered 2026-11-10: "a HIVE that is not within the specifications in
  the Field Acceptance Checklist may fall under criteria for an ARENA FAULT"). Use 8 POLLEN / 3+3 as the design
  assumption for gearing and shot counting, not as a guarantee. `TODO(measure on a real HIVE)` still stands for
  the actual number on the field you practise on.
- When a HIVE tips, its contents spill. They must **hit the floor before any robot collects them** (G409, no catching).
- Raised-CELL mouth height is only in Figures 9-10/9-11 (3P estimates 41-59 in, default 51 in). **TODO(read CAD).**
  A robot must fit in 29 in tall (§2.11), so every HIVE shot is a lob. [3P/INFERRED]
- **Starting state - RESOLVED 2026-11-10** [GUIDE: Event Field Setup Guide V1.0, §11.1 "Hive Setup"]:
  > "At the start of each match, the Hives should be tipped with the Cell of the Red Hive on the 'Audience' side
  > of the field tilted up, and the Cell of the Blue Hive on the 'Scoring' side of the field tilted up, as shown.
  > Each upward tilted Cell has [3] Nectar in it."

  Cross-referenced with the tag map in §2.12, the raised CELL's tags at kickoff are therefore
  **red 34-37** (audience side) and **blue 42-45** (scoring/opposite side); after one tip they become
  **red 30-33** and **blue 38-41**. [MANUAL 9.9] + [GUIDE §11.1].
  This is a **field-setup** instruction, so a mis-set HIVE is a setup error, not something to design around.
  The manual's own wording [MANUAL 10.3.1] is only the mnemonic "the CELL which 'points at' a FLOWER should be
  the one tilted down"; the per-alliance answer above comes from the field guide, not the manual.
  Also [MANUAL 10.3.1]: NECTAR in the starting CELL is placed against the CELL back wall, on the side nearest that
  alliance's ALLIANCE AREA - relevant if you plan a preload shot that relies on where the 3 NECTAR sit.
  **Still TODO:** the CELL mouths' field coordinates (§8 item 1) - no indexed text has them.
- **Design consequence [INFERRED, important]:** the aim target is *state dependent*. After a tip the other CELL (≈ 18.8 in
  away along the HIVE axis, and at a different height) becomes the target. Your alliance partner can tip it too, and
  there is no robot-to-robot comms, so aiming must not rely on counting only its own tips. `TurretConfig` currently
  encodes a high/low cell switch by robot Y (`CELL_HIGH_Y`, `CELL_LOW_Y`, `CELL_SWITCH_Y`), not a live vision read.

### 2.8 FLOWER [MANUAL §9.7, §10.5.2, G410, G418]
- Opening on top ≈ **4 in diameter**, ≈ **21.5 in** above the tiles, with a 1.25 in tall backstop. NECTAR is 3.6 in, so
  clearance is about 0.4 in. Treat it as a precision placement.
- Scoring volume = between the top ring and the middle ring.
- Bottom retrieval opening ≈ 3.55 in tall × 3.57 in deep. **Only POLLEN may be removed, and only from the bottom.**
  Entering is **top only** (G418).
- Lower ring on the floor, ≈ 0.4 in tall, with a ≈ 2.79 in hole that holds a POLLEN.
- **Owner** = the alliance whose top-most own-color NECTAR is in the FLOWER; the owner scores 2 per element inside, no matter
  who placed it. **Bottom NECTAR Bonus** (5) goes to the alliance with the bottom-most own-color NECTAR.
- G410 restricts **NECTAR** before 1:00 remaining (MAJOR FOUL per NECTAR). POLLEN is not time-gated [confirmed
  from G410 current text at TU14: "ROBOTS may not enter NECTAR into the FLOWER scoring volume..."].

### 2.9 GARDEN, LOADING ZONE, LEAVE, PARK [MANUAL §9.3, §10.5.3, §10.5.4 at TU14]
- GARDEN points: element at least partially in the zone, scored for the garden's alliance regardless of who placed it.
  **GARDENS are unprotected**; either alliance may remove elements.
- LEAVE: robot no longer contacts the perimeter wall (assessed at end of AUTO).
- PARK (TU14 wording): "To qualify for PARK points, a ROBOT must move so that it is at least partially in its
  ALLIANCE'S LOADING ZONE." (assessed at end of AUTO and at end of TELEOP). **The "must move so that" clause is
  new in TU14** - a robot that merely starts in the loading zone without moving does not qualify. §9.
- The glossary defines PARK as "a scoring achievement in which a ROBOT must move so that it is at least partially in
  its ALLIANCE'S LOADING ZONE" [MANUAL §16 Glossary, V14/TU14].

### 2.10 NECTAR flow [MANUAL §10.1, G426, G427, 3P for details]
- 5 NECTAR per alliance start in the ALLIANCE AREA. **One more may be entered per HIVE TIP** by that alliance, and **all remaining
  at ≤60 s**.
- Humans introduce NECTAR **only via the LOADING ZONE**, by hand, no tools, and it must contact the TILE in the LOADING ZONE
  before contacting a robot or field element (G427). Humans can never score into a HIVE or FLOWER.
- NECTAR that leaves the field goes back to that alliance's drive team.

### 2.11 Robot construction limits [MANUAL V1 §12 + TU]
- **Starting configuration:** fully stationary, within **18 × 18 × 18 in** (R102/R105).
- **R105 expansion:** after the match starts, the robot may expand but must stay within an **18 × 24 × 29 in** sizing volume
  (29 in is vertical from the field surface). It must be **physically** constrained to that without relying on software, must
  stay one assembly, and may not deliberately detach components (G416 enforces in-match).
- **R503 [MANUAL, TU14 text checked]:** at most **8 motors and 8 servos total**, across all mechanisms in all
  configurations (cap cut from 10 servos in TU00). CR servos count as servos. "All configurations" means the
  sum across every interchangeable mechanism you bring to an event - not per configuration. **Budget this early** (§5).
- **R504.C [MANUAL, TU14 text checked]:** servos may be modified **as the manufacturer specifies**, explicitly including "soft limits or
  modification for continuous rotation". R504.A also permits trimming the mounting bracket and output shaft/interface
  to fit; R504.B permits trimming leads and adding connectors/splices. Nothing else on an actuator may be modified.
- **No weight limit** [MANUAL R104: "There is no explicit weight limit"], but weight matters for speed and the field.
- **R501 Table 12-1** is the allowed-motor list (older drafts of this file called it "R510" - that number was wrong).
  WATTOS Stingray (WDM12) is on it, added in TU00. **R502 Table 12-2** is the servo table: rotational servo
  **≤ 8 W and ≤ 4 A at 6 V**; linear servo **≤ 1 A at 6 V**. Check a candidate servo against the Inspection Quick
  Reference before buying; if it is not pre-approved you must supply manufacturer specs.
- **Power gotcha [MANUAL R502]:** the REV Control Hub and Expansion Hub feed servos **5 V**. To get 6 V you need a
  goBILDA Servo Power Injector, REV Servo Power Module, Studica Servo Power Block or REV Servo Hub. A servo rated
  6-8.4 V may misbehave at 5 V. This decides your servo wiring, not just its firmware.
- **Current actuator count in code [CODE]:** 4 drive motors (`fl`, `fr`, `bl`, `br`) + `shooter` + `turret` + `lt` + `rt`
  = **8 motors (at the R503 cap)**; servos `gate` + `rflwr` + `lflwr` = **3 of 8**. No `roll` or `hood` in
  `robot.initBot` anymore, even though `RobotConstants` still mentions them.

### 2.12 AprilTags [MANUAL §9.9, tag IDs confirmed; positions still unextracted]
- 36h11 family, **3.25 in** square tags, in clusters of 4 on a sticker on the **bottom face of each CELL** (facing the tiles,
  bottom edge toward field center). 4 CELLS, so 16 tags.
- **Known IDs [MANUAL 9.9, unchanged at TU14].** The manual lists them literally:
  **30, 31, 32, 33** = red CELL on the side of the FIELD **opposite the audience**;
  **34, 35, 36, 37** = red CELL on the **audience** side;
  **38, 39, 40, 41** = blue CELL on the **audience** side;
  **42, 43, 44, 45** = blue CELL on the side **opposite the audience**.
  So RED HIVE = 30-37, BLUE HIVE = 38-45.
- **Which cluster is raised at kickoff - RESOLVED 2026-11-10** (Event Field Setup Guide V1.0 §11.1):

  | | up at kickoff | up after one tip |
  |---|---|---|
  | RED | **34-37** | 30-33 |
  | BLUE | **42-45** | 38-41 |

  Field-setup error is possible (a mis-tipped HIVE), so a runtime read would still own the decision if vision is
  re-added. **There is no vision code in the current working tree**; `RobotConstants` keeps the tag ID arrays and
  pipeline indexes as preserved constants only (§5).
- The tags ride on a moving structure, so they are targeting aids, **not static localization landmarks.** [3P: ViDAR marks
  them `localization: false`]. A raised CELL's tag row is reportedly ≈ 9.4 in higher than a lowered one [3P], so height can
  tell you which CELL is up. **TODO(verify).**
- **This is also the test for §8 item 3** [INFERRED]: at kickoff the red 34-37 cluster and the blue 42-45 cluster are
  the high ones. Aim the camera at each HIVE, read which physical side of the field the high cluster is on, and that
  fixes the audience direction in Pedro's frame without waiting for the CAD.

### 2.13 Rules that constrain mechanisms and code
Rule numbers below were checked via `get_rule` at **TU14** on 2026-12-20. Re-verify after any TU if you are quoting a
number to a referee. G-rule numbers changed in TU00 (the G407/G412 merge into G406 moved things).

- **G304 [current text checked at TU14]:** start correctly, eight conditions: (A) fully contained on your own alliance side —
  columns A-C red, D-F blue; (B) not attached to, entangled with or suspended from any field element; (C) touching
  the perimeter wall; (D) not contacting or inside a FLOWER scoring volume; (E) not in the LOADING ZONE; (F) inside
  the STARTING CONFIGURATION per R102/R103; (G) in contact with **exactly 4** POLLEN preloads, fully contained on
  your own side; (H) fully motionless after OpMode initialization.
- G305: select/INIT an OpMode; an AUTO OpMode must be selected **with the 30 s timer enabled**.
- G401 no drive-team interaction during AUTO. Only three exceptions (TU06 restated): press start within a momentary
  margin, press stop, or act for safety.
- **G402 [rewritten in TU06; current text checked at TU14] — no AUTO interference with the opposing alliance.**
  Violation: MAJOR FOUL per MATCH, plus a YELLOW CARD if STRATEGIC. Columns A-C are red, D-F are blue; each alliance
  has priority over the field and elements on its own side; driving into the opponent's side during AUTO "is a risky
  gameplay strategy that may be seen as STRATEGIC". Examples: controlling opponent-side elements, contacting an
  opponent on their side. Deflections after bouncing off something else are likely fine.
- G403/G404 powered motion of the robot **or any mechanism** is forbidden for the whole 8 s transition and after
  TELEOP ends until the Head Referee signals.
- G405 do not **deliberately** eject an element from the field, directly or by bouncing it off a field element or a
  robot. MAJOR FOUL per element. **TU08 safe harbour:** elements that leave the FIELD *during scoring attempts*, *as
  the result of a ROBOT blocking another ROBOT's scoring attempt*, or *as the result of ROBOT-to-ROBOT interactions*
  are **not** deliberate ejections and **not** violations.
- **R612 [TU08; current text checked at TU14] — critical power paths must stay unmodified.** A CUSTOM CIRCUIT must
  not directly alter the power or control path between the battery and main switch, main switch and a power
  regulating device, any two power regulating devices, or a power regulating device and an actuator. Any *dynamic*
  or *continuous-rotation* electrical interface along those paths (linear sliding contacts, **slip rings**) must be
  an **unmodified COTS item**. A home-made slip ring is illegal; a purchased one is fine. The current turret is a
  direct-drive motor with encoder, not a slip-ring joint.
- **G407 — control at most 4 elements at once.** Violation: VERBAL WARNING; MAJOR FOUL + YELLOW CARD per MATCH if
  STRATEGIC. 5+ at once is scrutinised; a momentary 5 that you immediately reverse is explicitly fine, 6+ while
  moving to a scoring location is the textbook STRATEGIC example. TU05 added: REPEATED 5+ is likely STRATEGIC even
  if you have a "keep 4, discard the rest" sorter. Capacity <= 4, software refuses a 5th.
- **G408 — do not control opponent NECTAR.** VERBAL WARNING; YELLOW CARD per MATCH if STRATEGIC. TU05 added:
  REPEATED control of opponent NECTAR is likely STRATEGIC **even if your sorter automatically spits it back out**.
- **G409 — no catching tipped-HIVE spill.** A robot may not catch or deflect an element released by a tipped HIVE
  until it has touched something else. VERBAL WARNING; YELLOW CARD per MATCH if STRATEGIC. Intent: spill hits the
  TILE floor first. Parking under a HIVE waiting for a tip, or having a wide-open top that scoops falling elements,
  are the named STRATEGIC examples.
- **G410 [current TU14 text] — no NECTAR into the FLOWER scoring volume until the last 60 s.** **MAJOR FOUL per
  NECTAR.** POLLEN is not restricted by this rule. Per 10.5.2, early elements still *score* but are penalised, so
  this is purely a time gate, not a legality gate.
- **G411 [rewritten TU09, clarified TU12; current TU14 text] — do not hoard SCORING ELEMENTS.** "An ALLIANCE may not
  prevent the opposing ALLIANCE from accessing more than 8 SCORING ELEMENTS." Violation: VERBAL WARNING; MAJOR
  FOUL and YELLOW CARD per MATCH if STRATEGIC. **TU12 added:** an alliance using its own NECTAR and/or POLLEN for
  typical offensive gameplay (elements scored in a FLOWER or HIVE, elements controlled by the robot) is **not** a
  violation. Corralling more than 8 relevant elements into a limited portion of the FIELD including the GARDEN, or
  actively positioning a robot to prevent opposing access, is likely STRATEGIC. The old "GARDEN is not a protected
  zone" sentence was deleted in TU09.
- **G412 [TU07 wording; current text checked at TU14] — robots must be under control.** Violation: **DISABLED +
  VERBAL WARNING**; DISABLED + YELLOW CARD per MATCH if subsequent violations during the event. Flailing outside the
  field or hitting field staff gets you switched off mid-match.
- G415 prohibits specific interactions with ARENA elements — but **scoring elements are excepted**, so it is not a
  ball-handling rule. G416 enforces R105's expansion limits in-match.
- **G417 — HIVE.** Launching into the **upward-facing** CELL is the only legal way to cause a TIP. Explicitly *not*
  strategic: ramming the frame at speed, ramming it repeatedly, launching at the CELL's external faces, impeding an
  opponent's tip, and a genuine miss that hits the outside of the CELL while aiming at the mouth. Named strategic:
  directing shots at an opponent's HIVE to stop their tip, contacting a HIVE directly or transitively.
- **G418 — FLOWER.** Enter elements only through the top; remove **only POLLEN, only through the bottom**. VERBAL
  WARNING; MAJOR FOUL + YELLOW CARD if STRATEGIC. Contacting the FLOWER while attempting a legal action, or knocking
  a scored POLLEN out while scoring another, is fine.
- **G419 / G420 — do not damage, tip or entangle opponents.** G419: VERBAL WARNING, MAJOR FOUL + YELLOW CARD per
  instance if STRATEGIC, **RED CARD if STRATEGIC and the opponent cannot drive**. TU07 added examples: disconnecting
  wires, disconnecting the battery, or powering off an opponent via a well-protected switch. G420 covers
  attach/tip/entangle. They are **mutually exclusive** — only the most punitive penalty applies.
- **G421 — 3-count on PINS.** Pinning is preventing an opponent's movement by contact, direct or transitive. Count
  stops once the robots separate by >= 2 ft for > 3 s, or either robot moves 2 ft from the pin point for > 3 s, or
  the pinner gets pinned. MAJOR FOUL per instance **plus an additional MAJOR FOUL every 3 s uncorrected**.
- **G426 / G427 / G428 are human rules.** G426: drive teams may enter NECTAR only once per own HIVE tip, or all
  remaining at <= 60 s — **MINOR FOUL per NECTAR**. G427: NECTAR goes in through the LOADING ZONE and must contact
  the TILE there before touching a robot or field element. G428: humans may not remove elements from the field.
  G423/G424/G425 cover controllers-off-limits, drive coaches not touching elements, and reach.
- **No launch-zone restriction exists in TU14 §11.4 (G401-G428).** DECODE's launch-zone rule did not carry over.
  [MANUAL, checked across §11 rules at TU13/TU14 on 2026-12-20] That means you may launch from anywhere on the field —
  but see G402 for AUTO.
- **"STRATEGIC" is a defined term [TU00]:** actions done for competitive advantage, including deliberate or reckless
  acts with foreseeable consequences. Accidental or unforeseeable acts can never be STRATEGIC. Most penalties
  escalate only when a referee judges STRATEGIC.
- Violation scale: VERBAL WARNING, MINOR FOUL (5 to opponent), MAJOR FOUL (20 to opponent), YELLOW CARD, RED CARD (DQ).
  Duration terms: MOMENTARY < ~3 s, CONTINUOUS > ~10 s, REPEATED = more than once in a match.

### 2.14 Strategy implications for software [INFERRED]
- A fast, accurate, repeatable **lob launcher + good retargeting** is worth more than anything else; 20 pts per tip.
- Ammunition is limited and shared: 40 POLLEN total on the field. Tips spill the CELL contents to the floor, so elements recirculate.
  Intake and cycle speed beat stockpiling (≤ 4 held).
- The last minute is its own mode: a **timer-driven state machine** that switches from tipping to NECTAR/FLOWER ownership
  to park. Reserve time to reach the LOADING ZONE (park = 5 pts, and feeds SWARM). Under TU14 PARK requires **moving**
  into the loading zone - check the robot is not relying on being parked there statically.
- AUTO targets: LEAVE (3) is nearly free; preload shots to tip the HIVE (20) are the main prize; PARK (5) if time allows.
  **There are currently no AUTO OpModes in the working tree** (§1, §8).

---

## 3. Software stack and conventions

### 3.1 What is actually in use (verified from files on 2026-12-20)
- **Dependencies - `build.dependencies.gradle` is the authority; it currently declares:**
  - FTC SDK `org.firstinspires.ftc:*:12.0.0` (Inspection, Blocks, RobotCore, RobotServer, OnBotJava, Hardware,
    FtcCommon, Vision) and `androidx.appcompat:appcompat:1.2.0`
  - **`dev.anygeneric:blazeftc:0.1.67`** and **`dev.anygeneric:blazeftc_pedro3:0.1.67`** (from
    `https://maven.anygeneric.dev/`) - added since the Nov snapshot. Do not remove without checking what uses them.
  - `org.solverslib:core:0.3.6`, `org.solverslib:pedroPathing:0.3.6` (on the classpath, **no current source imports
    SolversLib**)
  - **`com.pedropathing.ivy:pedro:1.1.1`** (on the classpath, **no current source imports Ivy** after the autos
    were deleted from the working tree)
  - `com.pedropathing:revhub:3.0.2`, `com.pedropathing:tuning:1.0.3` (used by `pedro/Constants.java` and
    `pedro/Tuning.java`)
  - `dev.frozenmilk.sinister:Sloth:0.3.2` and `com.acmerobotics.slothboard:dashboard:0.3.2+0.6.0` (Slothboard
    fork; version format `<Sloth>+<Dashboard>`; packages are upstream `com.acmerobotics.dashboard.*`). Do **not**
    also add upstream `com.acmerobotics.dashboard:dashboard` - same packages, duplicate classes.
- **Sloth hot-reload** is wired: root `build.gradle` has `classpath "dev.frozenmilk:Load:0.3.2"` and
  `https://repo.dairy.foundation/releases`; `TeamCode/build.gradle` applies `dev.frozenmilk.sinister.sloth.load`.
  Run configs `deploySloth` / `removeSlothRemote` exist in Android Studio's `Sloth` folder. Without the plugin
  and run configs, Slothboard's `/dash` will not load.
- **Architecture decisions currently in the tree:**
  - `subsystems/robot` is an abstract `com.qualcomm.robotcore.eventloop.opmode.OpMode` base. `initBot(mode)`
    constructs all hardware, sets motor directions/zero-power behavior, sets bulk caching on `"Expansion Hub 2"`,
    and calls `PinpointUtil.resetPosAndIMU(hardwareMap)` (a blocking ~300 ms sleep helper) at the end of INIT.
    It exposes `mecDrive()` (robot-centric mecanum with snap-filter thresholds 0.2/0.3) and some older unused
    shooter helpers (`setVelocity`, `update`, `updateShooter`) whose private gains are all **0** (§5).
  - `teleop/RedTeleop extends robot` overrides `init()`, `start()`, `loop()`, `stop()` (plain `OpMode` lifecycle,
    not `LinearOpMode`). There is **no BlueTeleop**, no `AutoAimTeleOp`, no `StaticShooterTeleOp`. `RedTeleop`
    handles both colors by hardcoded pose/targets if used for either.
  - `subsystems/Turret` + `TurretConfig`: single `DcMotorEx "turret"` with built-in encoder, positional-style
    PD/PIDF + static friction feedforward. `TurretConfig` is a Dashboard `@Config` class (mutable public statics,
    live-editable via Slothboard). Details §4.
  - Flywheel control in `RedTeleop` is a **private inner `PIDController` class** with its own constants
    (`SHOOTER_P/I/D/F`, `MAX_RPM`, tuned voltage, voltage compensation). `ShooterTunerV2` has a *different*
    controller (voltage feedforward `kS/kV` in volts + optional characterization). They are **not one shared
    implementation**; a gain tuned in one does not directly apply to the other. §5, §7.
  - Firing/gate is direct `gate.setPosition(...)` in `RedTeleop` from `gamepad2.right_bumper`; transfer/intake is
    direct `transferL/transferR.setPower(...)` from `gamepad2.a` / `gamepad2.x`. There is no `ShotSequence`.
  - `pedro/Constants.java` is the Pedro 3 entry point: `Follower(PinpointLocalizer, Mecanum, Foresight)`. The
    Pinpoint config and Foresight gains are **filled in with numbers** (not the old stub/TODO). `pedro/Tuning.java`
    registers `@Tuner` methods `mecanumTuner`, `foresightTuner`, `pinpointTuner`, `tests` (it does not rely on
    scanner auto-discovery of every `Procedure` subclass). The other `pedro/procedures/*` files (OTOS, OctoQuad,
    ThreeWheel*, TwoWheel) are vendored/unregistered.
  - `subsystems/PinpointUtil` kept and used by `robot.initBot` (`resetPosAndIMU`; `recalibrate` also exists).
  - `subsystems/looptimes` is a small loop-time telemetry helper used by `RedTeleop`.
  - **Deleted/superseded in the working tree and must not be referenced as existing:** all of `autos/`,
    `subsystems/ivyCommands`, `teleop/dtTest`, and the earlier `ShotMap`, `ShotRegression`, `ShotSequence`,
    `HiveAim`, `HiveCellResolver`, `LinearFit`, `ShotTable`, `AutoAimTeleOpBase`/Red/Blue, `PidfTuner`,
    `ShotMapTuner`. The old AGENTS decisions about Ivy autos, shot regression, single-implementation firing and
    chassis auto-aim describe deleted code; they are history only.
  - **Known code hazards [CODE]:** `robot.allHubs` is never populated, so `robot.bulkManual()` (called by
    `distanceShooterTuner`) will throw NullPointerException; `robot.initBot` only fetches `rflwr`, not `lflwr`, so
    `RedTeleop.updateFlower()` throws NullPointerException on `lflwr.setPosition(...)` when gamepad1.A is pressed;
    `initBot` only configures bulk caching for the hub named `"Expansion Hub 2"`; `TurretConfig` has several unused
    fields; `RedTeleop` declares `goalX/goalY` that are unused (the turret uses `TurretConfig.GOAL_X/Y`). See §5/§8.

### 3.2 SolversLib / Ivy notes (present on classpath, not used by current source)
- If you reintroduce SolversLib commands: `CommandScheduler` is a singleton; `CommandOpMode` resets it per OpMode;
  `SubsystemBase` auto-registers; command instances cannot be reused in two groups; `GamepadEx` is SolversLib-only.
- If you reintroduce Ivy autos: `Scheduler` is a static class, call `Scheduler.reset()` at the top of `runOpMode()`
  and `Scheduler.execute()` exactly once per loop; commands run in parallel by default so use explicit
  `sequential(...)`; call `follower.update()` yourself every loop. `PathChain` was removed in Pedro 3 (use
  `Paths.path(...)`), Ivy docs at `https://pedropathing.com/docs/ivy`. Read the Requirements and Priorities page
  before designing commands that touch the same mechanism.

### 3.3 Repository layout (actual working tree, 2026-12-20)
```
TeamCode/src/main/java/org/firstinspires/ftc/teamcode/
  config/     RobotConstants.java     (mostly stale/unused; see §5)
  pedro/      Constants.java (Pinpoint/Mecanum/Foresight config), Tuning.java (@Tuner registry)
              procedures/ ForesightTuner, MecanumTuner, OTOSTuner, OctoQuadTuner, PinpointTuner,
                          Tests, ThreeWheelIMUTuner, ThreeWheelTuner, TwoWheelTuner (vendored)
  subsystems/ robot.java              (abstract OpMode base: initBot, hardware fields, mecDrive)
              Turret.java             (encoder motor PIDF / aiming)
              TurretConfig.java       (@Config turret/cell constants)
              PinpointUtil.java       (resetPosAndIMU/recalibrate; used by robot.initBot)
              looptimes.java          (loop telemetry helper)
  teleop/     RedTeleop.java          (the only match teleop in working tree)
  tuners/     ShooterTunerV2.java     (flywheel voltage FF + characterization + burst stats)
              TurretTuner.java        (manual turret target step via gamepad1)
              distanceShooterTuner.java (distance -> velocity helper; currently calls broken bulkManual)
              miserful_servo_tuner.java (Dashboard gate position tuner)
```
No `TeamCode/src/test` directory exists. Old `autos/` files still exist in `HEAD` but are staged for deletion in
the working tree.

### 3.4 Coding rules
- **No mutable `public static` state shared across OpModes.** The old repo's leaked static config was a real bug
  source. Constants are `final` or live in one dashboard-tunable `@Config` object that each OpMode explicitly
  reinitializes. Note: `TurretConfig` and tuner `@Config` classes are mutable statics; `RedTeleop` has public static
  `startX/startY/goalX/...` fields. Treat that as debt to clean, not a pattern to spread.
- **Loop discipline:** bulk-read caching on every `LynxModule`; clear the cache once per loop (currently broken for
  MANUAL mode - see §3.1 hazard); `follower.update()` first, then commands. Avoid blocking calls and sleeps in the
  match loop. Telemetry via Dashboard; keep driver-station telemetry small. (`RedTeleop` throttles telemetry to 100 ms
  and battery reads to 500 ms; `ShooterTunerV2` throttles to 50 ms.)
- **Units:** radians and inches internally (Pedro). Convert degrees only at the edge. Name variables with units
  (`angleRad`, `distIn`). Wrap angles explicitly; a limited-range turret must not blindly use shortest-path error.
  Existing code mixes conventions (`TurretConfig` in degrees, shooter speeds in ticks/s in `RedTeleop` but
  `ShooterTunerV2` targets ticks/s too; `Turret` uses degrees).
- **Alliance:** one flag, set once in init. Mirror geometry in one place, never with scattered `if (red)` in
  commands. Current `Turret` has an `Alliance` enum for the aiming path, but `RedTeleop` doesn't use it (it passes
  the Pose overload with the fixed goal).
- **Match phase safety:** the current teleop has no `MatchClock`/phase helper. If autos/endgame logic are added,
  enforce §2.2 (zero outputs in the transition and after TELEOP, FLOWER logic after 60 s). Note `stop()` in
  `RedTeleop` zeroes drive/shooter/transfer and closes the gate, but does not explicitly zero the turret motor
  (the turret's motor power is not cleared in `stopAll()`!) - verify/fix for G404.
- **Every actuator has a software limit and a safe-stop.** The turret is a standard motor with encoder - it has
  software angle limits in `TurretConfig`, not CR-servo creep; keep limits/soft-stop and verify on hardware.
- Prefer deterministic, loggable state machines over ad-hoc flags. Log inputs and outputs of each control loop so a
  failure can be replayed.

### 3.5 Vision and localization
- Limelight 3A is not used anywhere in the current working tree. `RobotConstants` still holds the old
  `LIMELIGHT_NAME`, `PIPELINE_RED/BLUE` (0/1), tag ID filters, camera pitch/offset and aim constants from the
  deleted vision teleop; they are preserved reference only. Do not claim vision aim exists.
- Pipeline indexes: red = index 0, blue = index 1 (old decision; pipeline names in the Limelight UI are cosmetic).
- If vision is re-added, the old API notes that were verified against the SDK: `Limelight3A` (`setPollRateHz`,
  `start`, `pipelineSwitch`, `getLatestResult`, `isConnected`), `LLResult.getFiducialResults()`,
  `FiducialResult.getFiducialId()/getTargetXDegrees()/getTargetYDegrees()/getTargetPoseCameraSpace()`,
  `Pose3D.getPosition()` returning `Position{x,y,z,unit}` (`.toUnit(DistanceUnit.INCH)`). Camera space: X+ right,
  Y+ down, Z+ out of the lens; horizontal range with pitch `p` is `hypot(x, y*sin(p)+z*cos(p))` (using raw `z`
  is wrong by `cos(p)`). The HIVE tags ride moving CELLS and must never be fed to a localizer as landmarks.
- Localization today is **Pedro Pinpoint**: `pedro/Constants.java` configures `PinpointLocalizer` with
  `GoBildaPinpointDriver` name `"pinpoint"`, 4-bar pod, x offset `-2.757981367937223`, y offset
  `-2.4894726370263287`, x direction REVERSED, y direction FORWARD, DistanceUnit.INCH. `RedTeleop.init()` creates
  the follower and sets the starting pose (28.361..., 9.145..., 90 deg). `robot.initBot()` calls
  `PinpointUtil.resetPosAndIMU()` before that, so `RedTeleop`'s `setPose` runs after the reset - confirm this
  ordering is intended. `distanceShooterTuner` instead sets a different pose (5.804..., 132.660..., 270 deg).
- Latency matters if vision returns: do not close a fast loop on a raw single frame.

---

## 4. Turret and launcher implementation (current tree, 2026-12-20)

> **STATUS 2026-12-20 - the turret exists in code now, but it has no recorded pass/fail verification.**
> Commit history says "added turret functionality (NOT TESTED)" on 2026-12-13 and keeps changing it through
> 2026-12-20. Treat everything here as implemented-but-unverified until tested on the robot.

### 4.1 Hardware and geometry (`subsystems/Turret.java`, `subsystems/TurretConfig.java`)
- Turret actuator: **single `DcMotorEx` named `"turret"`**, encoder reset at construction
  (`STOP_AND_RESET_ENCODER`, so the zero reference is wherever the turret sits at INIT; there is no limit
  switch or stored homing reference - **TODO(verify zero position / homing)**). Then `RUN_WITHOUT_ENCODER` with
  `BRAKE`; `MOTOR_REVERSED = true`.
- `TPR = 8192`, `GEAR_RATIO = 66.0 / 38.0` (≈ 1.7368), `ENCODER_SIGN = 1`, `ticksPerDeg = TPR * GEAR_RATIO / 360`
  ≈ 39.52 ticks/deg. `currentAngleDeg = ENCODER_SIGN * motor.getCurrentPosition() / ticksPerDeg`.
- Mount offset `MOUNT_OFFSET_X = -3.66 in`, `MOUNT_OFFSET_Y = 0`; turret field position is
  `robotXY + R(heading) * [MOUNT_OFFSET_X, MOUNT_OFFSET_Y]`.
- Aiming math in `update(robotX, robotY, robotHeadingRad, goalX, goalY)`:
  ```
  angleToGoal       = atan2(goalY - turretY, goalX - turretX)
  robotRelative     = -angleToGoal + robotHeadingRad      // as implemented
  targetAngleDeg    = deg(robotRelative - rad(ROTATION_OFFSET))
  if (!enabled) targetAngleDeg = -ROTATION_OFFSET
  if (manualTargetEnabled) targetAngleDeg = manualTargetDeg
  wrap target to [-180, 180), then pick the equivalent angle (c, c+360, c-360) inside
  [minDeg = -MAX_LEFT_DEG = -205, maxDeg = MAX_RIGHT_DEG = 180] closest to currentAngleDeg;
  if none is inside, clamp to the limit range.
  ```
  `Turret.update(Pose p)` calls `update(p, 0, 0)`, which uses `GOAL_X = 57.6, GOAL_Y = 71.5`.
  **The pose overload is what `RedTeleop` uses every loop** (`turret.update(follower.pose())`) - so in match
  mode the turret currently aims at the fixed goal `(57.6, 71.5)`, not the raised CELL and not a vision target.
  The `AIM_SHIFT_*` fields in `TurretConfig` are never used by `Turret`.
- A second path `update()` (no arguments) implements an Alliance/cell switch: if `aiming && aimPose != null`,
  it picks `BLUE_CELL_X = 84` or `RED_CELL_X = 57.6`, and `CELL_HIGH_Y = 89.67` vs `CELL_LOW_Y = 51.43` based
  on `aimPose.y()` relative to `CELL_SWITCH_Y = 72 ± CELL_HYST = 2`; then calls the 5-arg update. `aiming` is
  false unless `startAiming()`/`setAiming(Alliance)` is called (e.g., `distanceShooterTuner` calls
  `turret.setAiming(Turret.Alliance.BLUE)`). `RedTeleop` never calls `setPose`, so the no-arg path is unused in
  match teleop. `do360Motion` and `enable360Motion`/`disable360Motion` are unused fields/methods.
- `ROTATION_OFFSET = 0`; `TUNED_VOLTAGE = 13` exists but is **not** used in the control law; `THRESHOLD`,
  `OVERLAP_DEG`, `TOF_SEC`, `AIM_SHIFT_*`, and the private `sotmOn` field are unused.

### 4.2 Control law (`Turret.pidf(error)`)
- P + I + D + static feedforward: `power = kP*error + kI*integralSum + kD*derivative + signum(error)*kF`.
  Gains from `TurretConfig`: `kP = 0.01`, `kI = 0`, `kD = 0.000`, `kF = 0.086`; first call initializes
  `lastError` and returns `kP*error + staticFF`. No output clamp, no integral clamp/anti-windup, no voltage
  compensation, no robot angular-velocity feedforward. `integralSum` is never reset when `update()` runs except
  in `reset()`. The motor is driven directly with `motor.setPower(lastPower)`.
- `RedTeleop.updateTurret()` calls `follower.update()` first, toggles `aimOn` with `gamepad2.y`, calls
  `turret.enable()`/`disable()`, then `turret.update(follower.pose())`. `getErrorDeg()` is telemetered as
  `"turret error"`. `aimOn` starts `true`.
- `Turret.reset()` exists (`STOP_AND_RESET_ENCODER` + clear integral/firstRun). Not called by `RedTeleop` after
  init. No hard-stop homing routine exists in the current code.
- `RedTeleop.stopAll()` currently zeroes drive, shooter, transfer and closes the gate but **does not call
  `turret` stop/zero**; `Turret` has no stop method. Check G404 (motionless at end of TELEOP) before competition.

### 4.3 Launcher / feed / gate / flower (actual `RedTeleop` behavior)
- **Flywheel:** `shooter` is `DcMotorEx "shooter"`, `RUN_WITHOUT_ENCODER`, `FLOAT` in `robot.initBot`.
  `RedTeleop` reads `shooter.getVelocity()` (ticks/s), converts with `TICKS_PER_REV = 28` to RPM, and controls
  using its inner `PIDController`:
  `SHOOTER_P = 0.006`, `SHOOTER_I = 0`, `SHOOTER_D = 0`, `SHOOTER_F = 1`, `SHOOTER_MAX_RPM = 5200`,
  `SHOOTER_TUNED_VOLTAGE = 13.0`, `SHOOTER_MOTOR_THRESHOLD = 0.005` (write only when power changes by more
  than this). Velocity mode: proportional + voltage feedforward `kF * target/5200` plus P/I/D, all scaled by
  `13.0 / max(voltage, 1.0)`. `START_TARGET_TPS = 2155` ticks/s default target; `gamepad2.dpadUp/down` changes
  `targetVelocity` by `velocityStepTps = 15` ticks/s; target < 0 clamps to 0; targetRPM <= 0 => power 0.
  **When `gamepad2.a` is held** (same button as intake), `RedTeleop` bypasses the PIDF and uses bang-bang:
  `shooterVelTps < targetVelocity - BANG_DEADBAND_TPS (50) ? BANG_POWER (1.0) : 0`. That coupling is
  suspicious - verify whether it is intentional before changing.
- **Gate:** `Gate` servo `"gate"`, `gateClosedPos = 0.47`, `gateOpenPos = 0.3` (fields in `subsystems/robot`,
  NOT `RobotConstants`). `initBot` sets closed 0.47. `RedTeleop.updategate()` sets open 0.3 while
  `gamepad2.right_bumper`, else closed 0.47. `stopAll()` re-closes to 0.47. `RobotConstants.GATE_REST_POS/FIRE_POS`
  (0.55/0.75) are stale and unused.
- **Transfer/intake:** `lt` and `rt` motors; `lt` direction REVERSE, `rt` FORWARD; `BRAKE` zero-power.
  `RedTeleop.updateTransfer()`: `gamepad2.a` -> +1.0 on both; `gamepad2.x` -> -0.5 on both; else 0.0.
  (`RobotConstants.TRANSFER_POWER = 1.0` is not referenced by `RedTeleop`.)
- **Flower servos:** `rflwr` (REVERSE) and `lflwr`; positions `rflwr_down/lflwr_down = 0.2`,
  `rflwr_up/lflwr_up = 0.7` (fields in `robot.java`); `gamepad1.aWasPressed()` toggles `flowerDown` and sets
  both. **Known bug:** `initBot` only fetches `rflwr`; `lflwr` is never looked up (`robot.lflwr` stays null until
  something assigns it), so the first `gamepad1.A` press calls `lflwr.setPosition(...)` and throws
  NullPointerException. Also neither servo is initialized to a position in `initBot` (only `rflwr` direction is
  set), so before the first toggle they hold whatever they powered up at. `RobotConstants.FLOWER_*`
  (`"flwrl"`, `"flwrr"`, 1.0, NaN) are stale and unused. Verify the hardware names/directions and park positions.
- **Drive:** `robot.mecDrive()` reads gamepad1 left stick Y/X and right stick X; snap filters
  `SNAP_FWD = 0.2`, `SNAP_STRAFE = 0.3`; standard mecanum formula with `fl`/`bl` `FORWARD`, `fr`/`br` `REVERSE`,
  all `BRAKE`. (Note `RobotConstants.LEFT_SIDE_REVERSED` is not used here.)
- **RedTeleop controls summary:** gamepad1 left stick translate / right stick rotate, gamepad1 A toggle flower;
  gamepad2 left/right? (not used except listed), gamepad2 Y toggle turret aim, gamepad2 dpad up/down flywheel
  target ±15 tps, gamepad2 right bumper open gate, gamepad2 A intake+ and forces flywheel bang-bang, gamepad2 X
  reverse transfer. No start/init motion is guaranteed: `initBot` calls `PinpointUtil.resetPosAndIMU()` but
  does not command drive/shooter; `gate.setPosition(closed)` and `rflwr` direction setup happen at init
  (`gate` is a servo - check whether moving it at INIT violates G403/G304.H on this robot; it was already the
  pattern in `robot.java`).

### 4.4 Tuning workflow (current tuners)
- **`ShooterTunerV2`** (`@Config @TeleOp "Shooter Tuner V2"`): Dashboard-tunable voltage-feedforward flywheel
  controller (`kS = 0.8094 V`, `kV = 0.004139 V/(tick/s)`, `kP = 0`, `kShot = 0`, `TARGET_VELOCITY = 1500`
  ticks/s, `TOLERANCE = 40`, `READY_EXIT_MULT = 1.5`, `BRAKE_THRESHOLD = 100`, `MAX_BRAKE = 0.3`, etc.).
  `gamepad2.b` toggles shooter on; `gamepad2.x` runs a 6-step voltage characterization (`CHAR_MAX_VOLTS = 10`,
  `CHAR_SETTLE_MS = 1500`, `CHAR_SAMPLE_MS = 500`) and fits `kS`/`kV`; `dpadUp/Down` ±25 tps; `gamepad2.a`
  transfer L 1 / R 0.5; `gamepad2.right_bumper` transfer R 1 and sets gate to `gateClosedPos` else `gateOpenPos`
  (note: this is the opposite gate polarity from `RedTeleop`, where the bumper opens the gate - verify intended!).
  It logs dips/recovery on bumper hold and loop timing. It does **not** apply the characterized gains to
  `RedTeleop`'s controller automatically.
- **`TurretTuner`** (`@Config @TeleOp`): manual target stepping on `gamepad1`:
  A=45, B=90, Y=175, X=-45, dpad_up=-90, dpad_right=-180, dpad_left=-175, right_bumper=0 deg; calls
  `turret.update(0, 0, 0, 100, 0)` and prints target/current/error/power/kP/kD. `turret.setManualTarget(0)` in
  init. Verify `TurretConfig` gains/limits with this on a bench/robot.
- **`distanceShooterTuner`** (`@Config @TeleOp`): starts follower at `(5.8047194080080144,
  132.66073466317803, 270 deg)`, sets `turret.setAiming(Turret.Alliance.BLUE)`, logs
  `dist = hypot(aimX - p.x(), aimY - p.y())` with `velocity = 2300` when `gamepad1.aWasPressed()`, drives via
  `ManualDrive.driveOrHold`, calls `setVelocity(velocity)` and `update()` from `robot`. **Currently suspect:**
  it calls `bulkManual()` which will NPE because `allHubs` is null; `robot.update()` uses private gains
  `kS=kV=kP=kShot=0` so `setVelocity` never spins the shooter; `getAimX/Y` reads the turret's last aim (set by
  `turret.update()` only when `aiming` has a pose, and `follower.update()` comes after). Do not trust its numbers
  until fixed.
- **`miserful_servo_tuner`** (`@Config @TeleOp "miserful servo tuner"`): LinearOpMode with Dashboard
  `gatePos = 0.5`, clips 0..1 to `"gate"`, telemetry. Use for finding gate positions; remember the two hardcoded
  gate positions in `RedTeleop`/`robot.java` must be updated together if you change them.

### 4.5 What to borrow / avoid from the reference repos (RevAmped-Decode-V2, FTC-23849-DECODE)
- Borrow: limit-switch/hard-stop zeroing; a `reached()` command racing a real condition against predicted move
  time; separate slew/track PIDF sets; a clean geometry/shot-math class with a hood/RPM LUT.
- Avoid (all still relevant - current code has some of these): mixing units inside feedforward (RPM vs ticks/s vs
  volts), a loop that claims to iterate but never feeds back, a pivot offset that exists but is unused, static
  startup positions for auto->teleop, vision-only aiming with no setpoint, spamming pipeline switches, duplicate
  constants for one mechanism (see §5/§7).

---

## 5. Constants registry (working tree as of 2026-12-20)

`config/RobotConstants.java` was designed as the single constants file, but the current code does **not** use it
as one: `RedTeleop`, `subsystems/robot`, `subsystems/TurretConfig`, `ShooterTunerV2`, and `pedro/Constants` all
carry their own hardcoded or `@Config` values. **The tables below are the actual values in code, not a claim
that they are measured.** All still need `TODO(measure)`/`TODO(tune)`/`TODO(verify)` unless proven otherwise.

### 5.1 Values actually read at runtime

| Where | Constant | Value in code | Status |
|---|---|---|---|
| `pedro/Constants.java` | drivetrain names | `fl`, `fr`, `bl`, `br`; FR/BR REVERSE, FL/BL FORWARD | [CODE] filled, verify against DS config on robot |
| `pedro/Constants.java` | Pinpoint | name `"pinpoint"`, `goBILDA_4_BAR_POD`, xPodOffset `-2.757981367937223`, yPodOffset `-2.4894726370263287`, xPodDirection REVERSED, yPodDirection FORWARD, INCH | [CODE] filled; commit 2655293 says retuned after dt fix; re-run PinpointTuner if pod changed |
| `pedro/Constants.java` | Foresight gains | primary/secondary translational P (forward 0.2677/0.0989, lateral 0.3335/0.1232 at 2.5 in breakpoint), coast 0.0113846, brake 0.0096769, heading P 3.14779, heading brake coeffs, linear/quadratic brake coeffs, max forward 84.22 in/s, max strafe 70.74 in/s, natural decel 26.64/48.50 | [CODE] filled (not TODO); treat as tuned for this robot, re-run ForesightTuner if drivetrain changes |
| `subsystems/robot.java` | gate positions | `gateClosedPos = 0.47`, `gateOpenPos = 0.3` | [TODO(verify)] latest commit changed gate positions; differs from `RobotConstants` and from `ShooterTunerV2` usage |
| `subsystems/robot.java` | flower positions | `rflwr_down/lflwr_down = 0.2`, `rflwr_up/lflwr_up = 0.7` | [TODO(verify)] servo names `rflwr`/`lflwr`; `rflwr` reversed |
| `subsystems/robot.java` | drive snap filters | `SNAP_FWD = 0.2`, `SNAP_STRAFE = 0.3` | [CODE] tuning by feel; verify |
| `subsystems/robot.java` | legacy shooter helpers | `kS = kV = kP = kShot = 0`, `TOLERANCE = 40`, `READY_EXIT_MULT = 1.5`, `BRAKE_THRESHOLD = 100`, `MAX_BRAKE = 0.3` | [CODE] **unused by RedTeleop**; used (with zero gains = never spins) by `distanceShooterTuner` |
| `subsystems/Turret.java` / `TurretConfig.java` | turret geometry | `TPR = 8192`, `GEAR_RATIO = 66.0/38.0`, `ENCODER_SIGN = 1`, `MOTOR_REVERSED = true`, `MOUNT_OFFSET_X = -3.66`, `MOUNT_OFFSET_Y = 0`, `ROTATION_OFFSET = 0` | [TODO(verify)] no measurement record in repo |
| `subsystems/TurretConfig.java` | turret limits | `MAX_RIGHT_DEG = 180`, `MAX_LEFT_DEG = 205` -> target range `[-205, +180]` | [TODO(verify)] matches cable/mechanical range? |
| `subsystems/TurretConfig.java` | turret gains | `kP = 0.01`, `kI = 0`, `kD = 0.000`, `kF = 0.086` (static friction FF) | [TODO(tune)] dashboard `@Config` |
| `subsystems/TurretConfig.java` | aiming target | `GOAL_X = 57.6`, `GOAL_Y = 71.5`; `RED_CELL_X = 57.6`, `BLUE_CELL_X = 84`, `CELL_HIGH_Y = 89.67`, `CELL_LOW_Y = 51.43`, `CELL_SWITCH_Y = 72`, `CELL_HYST = 2` | [TODO(verify)] provenance unknown; `GOAL_X/Y` are what RedTeleop actually uses; cell constants only used by unused no-arg `update()` path |
| `subsystems/TurretConfig.java` | unused | `THRESHOLD = 1`, `TUNED_VOLTAGE = 13`, `OVERLAP_DEG = 7`, `AIM_SHIFT_MAX_IN = 0`, `AIM_SHIFT_RANGE_IN = 40`, `AIM_SHIFT_SIGN = 1`, `TOF_SEC = 0.5`, private `sotmOn = false` | [CODE] dead fields - remove or implement; do not assume they do something |
| `teleop/RedTeleop.java` | start pose | `startX = 28.361274458963166`, `startY = 9.144650849457541`, `startHeadingDeg = 90`; fields `goalX/goalY = 57.6/71.5` are **unused** | [TODO(verify)] G304 legal start / alliance orientation; `setPose` after `initBot`'s Pinpoint reset |
| `teleop/RedTeleop.java` | flywheel | `TICKS_PER_REV = 28`, `SHOOTER_P = 0.006`, `SHOOTER_I = 0`, `SHOOTER_D = 0`, `SHOOTER_F = 1`, `SHOOTER_MAX_RPM = 5200`, `SHOOTER_TUNED_VOLTAGE = 13.0`, `SHOOTER_MOTOR_THRESHOLD = 0.005`, `START_TARGET_TPS = 2155`, `velocityStepTps = 15` | [TODO(tune/verify)] distinct from `ShooterTunerV2` gains; units RPM in PID vs ticks/s target |
| `teleop/RedTeleop.java` | flywheel fallback | uses `RobotConstants.BANG_DEADBAND_TPS = 50`, `BANG_POWER = 1.0` when `gamepad2.a` held | [CODE] odd coupling; verify |
| `teleop/RedTeleop.java` | PIDF internals | velocity deadband `0.15` (only applies if `isVelocity=false`, so unused here), `ffRampRange = 5.0` (non-velocity only), voltage comp `13.0/max(v,1.0)`, `Range.clip(-1,1)` | [CODE] |
| `tuners/ShooterTunerV2.java` | characterization/gains | `kS = 0.8094`, `kV = 0.004139`, `kP = 0`, `kShot = 0`, `TARGET_VELOCITY = 1500`, `TOLERANCE = 40`, `READY_EXIT_MULT = 1.5`, `BRAKE_THRESHOLD = 100`, `MAX_BRAKE = 0.3`, `VELOCITY_TAU_MS = 0`, `VOLTAGE_REFRESH_MS = 500`, `POWER_DEADBAND = 0.002`, `TELEMETRY_MS = 50`, `CHAR_MAX_VOLTS = 10`, `CHAR_STEPS = 6`, `CHAR_SETTLE_MS = 1500`, `CHAR_SAMPLE_MS = 500` | [TODO(verify/tune)] `@Config`; units are **volts** feedforward (`(kS+kV*vel)/vbat`), unlike RedTeleop |
| `tuners/TurretTuner.java` | manual targets | `trgt1..trgt7 = 45, 90, 175, -45, -90, -180, -175`; RB -> 0 | [CODE] test targets |
| `tuners/distanceShooterTuner.java` | target/start | `velocity = 2300`; startPose `(5.8047194080080144, 132.66073466317803, 270 deg)`; alliance BLUE | [TODO(verify)] currently has broken `bulkManual()` call + zero gains path |
| `tuners/miserful_servo_tuner.java` | gate test | `gatePos = 0.5` | [CODE] Dashboard tuner |

### 5.2 `config/RobotConstants.java` — current status (mostly NOT read by current code)
Only `BANG_DEADBAND_TPS` and `BANG_POWER` are referenced by `RedTeleop` (via `import static`); `pedro/Constants`
wildcard-imports the class but uses none of its values. Everything else here is stale or reserved for deleted code:

- **Drive names** `LF_NAME="lf"`, `LR_NAME="lr"`, `RF_NAME="fr"`, `RR_NAME="ff"`, `LEFT_SIDE_REVERSED=true` -
  not used; actual `robot.initBot` uses `fl`, `bl`, `fr`, `br` and its own directions.
- **Transfer** `TRANSFER_L_NAME="lt"`, `TRANSFER_R_NAME="rt"`, `TRANSFER_POWER=1.0` - names match robot hardware
  but these constants are not used by `RedTeleop` (it uses literal `"lt"`, `"rt"` in `robot.java` and hardcodes
  +1.0/-0.5).
- **Roller `"roll"`** comment/block - **no such motor is fetched in `robot.java` anymore**. Dead.
- **Flower** `FLOWER_L_NAME="flwrl"`, `FLOWER_R_NAME="flwrr"`, `FLOWER_DEPLOY_POS=1.0`, `FLOWER_STOW_POS=NaN` -
  stale names/positions; actual `rflwr`/`lflwr`, 0.2/0.7. Dead.
- **Shooter** `SHOOTER_NAME="fly"` - stale; actual hardware name is `"shooter"` in `robot.java`. `LAUNCH_KP=0.0011`,
  `KI=0`, `KD=0`, `KF=1.4`, `LAUNCH_VEL_TOLERANCE_TPS=50`, `DEFAULT_LAUNCH_VEL_TPS=0` - not referenced by any
  current file (RedTeleop has its own zeros/values). `BANG_TARGET_TPS=2050` and `BANG_SPINUP_TIMEOUT_MS=2500` -
  unused. Comments claiming hub PIDF/`RUN_USING_ENCODER` are stale: `robot.java` sets `RUN_WITHOUT_ENCODER`.
- **Hood** `HOOD_NAME`, `HOOD_MIN/MAX/DEFAULT_POS = NaN` - no hood hardware in `robot.java`; dead.
- **Shot regression** `SHOT_DISTANCES_IN`, `SHOT_VELOCITIES_TPS`, `SHOT_HOOD_POS` (all `{}`), `SHOT_FIT_MAX_DEGREE=2` -
  references deleted `ShotMap`/`ShotRegression`/`ShotMapTuner`; dead.
- **Gate** `GATE_NAME="gate"`, `GATE_REST_POS=0.55`, `GATE_FIRE_POS=0.75` - stale positions; actual gate positions
  are `robot.gateClosedPos=0.47` / `gateOpenPos=0.3`. (The gate hardware name is still `"gate"` in `robot.java`.)
- **Limelight** `LIMELIGHT_NAME="limelight"`, `PIPELINE_RED=0`, `PIPELINE_BLUE=1`, `RED_TAG_IDS`, `BLUE_TAG_IDS`,
  `CAMERA_PITCH_UP_DEG=40`, `CAMERA_YAW_OFFSET_DEG=0`, `CAMERA_FORWARD_OFFSET_IN=0`, `AIM_CLUSTER_GAP_DEG=3`,
  `AIM_KP=0.02`, `AIM_DEADBAND_DEG=1`, `AIM_MAX_TURN=0.8`, `AIM_SLEW_PER_SEC=2.5`,
  `AIM_TARGET_TIMEOUT_MS=150`, `TIP_MOVE_THRESHOLD_IN=NaN`, `TIP_MAX_FRAME_AGE_MS=250` - preserved old vision
  constants; **no current file reads them** because the vision teleop/`ivyCommands` were deleted.
- **RGB colors** `red=0.279`, `orange=0.317`, `yellow=0.36`, `green=0.5`, `blue=0.61`, `indigo=0.67`,
  `violet=0.7`, `white=1` - unused by current code.

---

## 6. Testing and verification protocol

1. **L0 (compile):** `./gradlew :TeamCode:assembleDebug :TeamCode:testDebugUnitTest --console=plain`.
   **Green as of 2026-12-20** (`BUILD SUCCESSFUL`, with Java 8 obsolete-target warnings). `testDebugUnitTest` is
   `NO-SOURCE` - Gradle reports success when no tests ran, so **do not claim tests pass**.
2. **L1 pure-math unit tests:** **none exist right now.** `TeamCode/src/test` was deleted along with the old
   `ShotRegressionTest`/`LinearFit` tests. If you add pure helpers, put JUnit tests there and read the XML
   results (`TeamCode/build/test-results/testDebugUnitTest/*.xml`) rather than trusting "BUILD SUCCESSFUL".
3. **L2 simulation:** none.
4. **L3 on-robot OpModes:** the four tuners provide manual bench tools (gate position, turret target steps,
   shooter characterization/readiness, distance logging), but none has explicit PASS/FAIL criteria and none has
   a recorded result. Before trusting the turret, verify at minimum: direction sign vs encoder sign, encoder zero
   reference at INIT, target/error sign in `TurretTuner`, limit behavior at ±limits, whether `aimOn`/tracking
   responds correctly to `follower.pose()`, and that `stop()` leaves the turret motor at 0 (G404). Before
   trusting the shooter, run `ShooterTunerV2` and decide how its gains map to `RedTeleop`'s RPM-domain PIDF (they
   are different laws). **Propose pass criteria and get the user's agreement; do not invent thresholds silently.**
5. **L4 match rehearsal:** no AUTO exists in the working tree and no full-match rehearsal is recorded. If autos
   are restored/rebuilt, run 30 s AUTO + 8 s transition + 2:00 TELEOP, both alliances, legal starts, repeated,
   shot-by-shot logging.
6. **"Bulletproof" is the user's call.** Report numbers (trials, success rate, worst-case error, conditions:
   battery level, alliance, start position) and name what you did *not* test. Passing the Gradle build is not
   evidence of robot behavior.

---

## 7. Lessons from the old repo ("Quantum-Coders-V2", DECODE) — do not repeat

- Turret ran **positional servos open-loop**; the encoder only fed telemetry and an `isAimed()` check; the PIDF
  object was created and never used. (Current turret is a real motor+encoder PIDF - keep it closed-loop and
  verify it.)
- Per-zone trims of **-28° / -36.5°** and per-shot auto offsets (about -22° to -26.5°), plus vision offsets of
  15-40°, hid a wrong geometry model. A real model needs ≈ 0° trim.
- The turret aimed at the **field corner** (144,144) / (0,144) while the shot-speed solver used a different goal
  point (≈ (132,138) / (133,133)). Two goal definitions in one system produced position-dependent error.
  **Current code is at risk of the same class of bug:** `RedTeleop`'s unused `goalX/goalY` (57.6,71.5),
  `TurretConfig.GOAL_X/Y` (57.6,71.5), `TurretConfig.BLUE_CELL_X/RED_CELL_X/CELL_*_Y` (84/57.6, 89.67/51.43),
  and `Autos`/`distanceShooterTuner` are all separate target definitions. Pick one geometry source before adding
  modes.
- `setAngleOffsetDegrees` wrote the same value to both the vision offset and the close trim, overwriting
  calibration and double-applying.
- The two turret servos were configured with **different directions in different files** (center-hold vs.
  calibrate vs. aiming). Current code centralizes `MOTOR_REVERSED`/`ENCODER_SIGN` in `TurretConfig`; keep it that
  way and verify the sign with `TurretTuner`.
- Public-static config mutated by OpModes leaked between OpModes. `TurretConfig`, tuner `@Config`, and
  `RedTeleop` public statics can repeat this if not reset explicitly.
- Encoder zero was set by a runtime button press and never persisted; harmless for positional servos, **fatal for
  CR mode**. Current turret zeroes its encoder in `Turret`'s constructor (at INIT) and has no saved/hard-stop
  reference - decide how zero is guaranteed on every match start.
- CR zero-drift was already observed once; plan for it if a CR servo ever replaces the current encoder motor.

---

## 8. Open questions / verify list (resolve before relying on them)

1. **CELL mouth field coordinates and height** (§2.7, §5). No indexed text has them. `TurretConfig` now contains
   `GOAL_X/Y = 57.6, 71.5`, `RED_CELL_X = 57.6`, `BLUE_CELL_X = 84`, `CELL_HIGH_Y = 89.67`, `CELL_LOW_Y = 51.43`,
   `CELL_SWITCH_Y = 72`, `CELL_HYST = 2`, but there is no measurement/CAD source in the repo and the
   `RedTeleop` match path uses the fixed `GOAL_X/Y`. **TODO(verify provenance against the 3D CAD / tape measure a
   real HIVE, and confirm which coordinate is the raised-CELL mouth for each alliance/state).** Tip threshold is
   resolved (§2.7: `[8] POLLEN` or `[3] NECTAR + [3] POLLEN`, calibration spec not a rule).
2. AprilTag IDs resolved (§2.12); **no vision code exists in the working tree**, and whether the up/down CELL
   tag-row height difference (~9.4 in, 3P) is usable is still `TODO(verify)`. If vision is rebuilt, the old
   `RobotConstants` IDs/pipelines are available but unverified against the current robot.
3. **Pedro coordinate frame ↔ field orientation:** frame resolved from Pedro's field diagram (141.5 × 141.5,
   origin corner, +x right / +y up, heading CCW, HIVE centre (70.75, 70.75), red low-x / blue high-x), **still
   open:** which corner is the audience direction, and therefore whether red is x < 70.75 under every field setup.
   Verify the current start poses (`RedTeleop` `(28.36, 9.14, 90°)`, `distanceShooterTuner` `(5.80, 132.66, 270°)`)
   against G304 legal starting positions and the actual field.
4. **Rules resolved:** G410 is NECTAR-only; no launch-zone rule in TU14; G411 is now the 8-element hoarding rule
   with TU12 offensive-play clarification (§2.13). Rule numbers/current text are per TU14 - re-check after each
   Thursday TU.
5. **Allowed motors/servos and power limits:** R501/R502 tables, R503 = 8/8 verified. Current robot uses 8/8
   motors (drive 4 + shooter + turret + lt + rt) and 3/8 servos (gate + two flower); no room for another motor
   without dropping one. Still open: which physical servo each mechanism uses and the 5 V vs 6 V hub/power-injector
   question (§2.11).
6. **Starting state of each HIVE** resolved by Event Field Setup Guide V1.0 §11.1: red audience-side CELL up
   (tags 34-37), blue scoring-side CELL up (tags 42-45), each with `[3] NECTAR` (§2.7, §2.12). Runtime field-setup
   errors remain possible.
7. **Regional / Championship RP thresholds:** still TBA in Table 10-3 at TU14; all-other-events numbers are 16 pts /
   4 tips / 7 tips (§2.6).
8. **Library pins:** `dev.anygeneric:blazeftc:0.1.67` + `blazeftc_pedro3:0.1.67` appeared since Nov; check what
   depends on them before upgrading/removing. SolversLib 0.3.6 / Pedro 3.0.2 / Ivy 1.1.1 / Slothboard
   0.3.2+0.6.0 pins should be re-checked against changelogs before any upgrade.
9. **Turret verification [TODO]:** encoder zero reference and sign (constructor resets at INIT; `MOTOR_REVERSED=true`,
   `ENCODER_SIGN=1`, current angle formula), PIDF gains/limits (`MAX_RIGHT_DEG=180`, `MAX_LEFT_DEG=205`), whether
   the `robotRelative = -angleToGoal + heading` formula is correct on this robot's mounting orientation, whether
   `RedTeleop` should aim at a fixed `(57.6, 71.5)` or at the CELL state/alliance target, and whether `stop()`
   needs to cut turret power for G404. No measurement record exists.
10. **Constants/duplicates cleanup [TODO]:** `RobotConstants` is mostly stale and contradicts current code
    (shooter name `"fly"` vs `"shooter"`, gate 0.55/0.75 vs 0.47/0.3, flower names/positions, dead roll/hood/ShotMap/
    vision fields). `RedTeleop` flywheel PIDF and `ShooterTunerV2` voltage-FF controller are independent
    implementations; gate polarity differs between `RedTeleop` (RB opens) and `ShooterTunerV2` (RB closes). Decide
    one source of truth per mechanism and one gate polarity, then delete the dead constants.
11. **Known bugs to fix before reliance [TODO]:** `robot.allHubs` is null (never assigned) so `bulkManual()` NPEs
    (called by `distanceShooterTuner`); `robot.initBot` never fetches `lflwr` (line 78 only gets `rflwr`), so the
    `lflwr` field is null and `RedTeleop`'s flower toggle NPEs on gamepad1.A; `initBot` only sets bulk caching on
    `"Expansion Hub 2"` and in MANUAL mode never clears it; `distanceShooterTuner` uses `robot.update()` with
    all-zero gains so its shooter never spins; `RedTeleop` does not zero the turret in `stopAll()`; `Turret` has
    no homing/hard-stop zero; `RedTeleop`'s `gamepad2.a` couples intake to a bang-bang flywheel path (verify
    intent).
12. **AUTO modes:** all `autos/*` are staged for deletion; confirm whether the team is rebuilding autos or intends
    to drop them before planning any AUTO work. (Anything from the old `TwoTip*`/Ivy/ShotMap design is not in the
    working tree.)

---

## 9. Team Update log (TU00 → TU14)

Source: the **combined** Team Update document and the manual, read through the FTC MCP on **2026-12-20**
(`sync_status`: manual version **TU14**, published **2026-12-17**; indexed sections §10/§12/§13 TU14, §11 TU13,
§9 TU06; combined Team Update source TU00-TU14 with 34 entries; Q&A board 2027@a934d0555ae8 with 72 answered
items). At the source both are PDFs; `cm-html` renders the manual to text. The MCP changelog index is not
complete (no TU11/TU13 entries), so rows marked "not captured" must be re-checked against the live source.

### 9.1 What each update changed, and whether it hits us

| TU | Date | Changes | Hits us? |
|---|---|---|---|
| **TU00** | 2026-09-12 | New "spirit of the rule" manual philosophy; **STRATEGIC** added as a defined term; **Competition Integrity Contract** + **G202** added; **G406** merges the old G407 (don't damage elements) and G412 (don't damage the field) — this is why G-numbers moved; Section 13 renumbered; T301 (2 people may talk to the Head Ref) and T701 (2 students in alliance selection); **R503 servo cap 10 → 8**; **R501** gains WATTOS Stingray; **R801** extended to pneumatic actuators, high-speed blowers, vacuums; **R101**, **R201**, **E510** added; old gamepad-restriction rule (was R903) removed, so **R903 is now "OPERATOR CONSOLE physical requirements"**. | **Yes** |
| **TU01** | 2026-09-17 | Figure 9-10 "Bottom of HIVE above TILES" corrected to **30.6 in (77.70 cm)**; G204 example fixed G426 → G427; 10.6.1 duplicate text removed. | **Yes** — HIVE geometry |
| **TU02** | 2026-09-24 | Table 10-6 violation examples expanded (REPEATED, STRATEGIC, per-element, 3-second-count escalation); G420 tip/entangle examples; G423/G424/G425 penalty attribution; G426 NECTAR timing. | **Yes** — G426, G420 |
| **TU03** | 2026-10-01 | 10.3.4 preload wording ("held in or on", or "placed on the TILES"); **G304.G "in contact with exactly 4 POLLEN pre-loads"**; outreach definitions. | **Yes** — G304 |
| **TU04** | 2026-10-08 | Escalation Guidelines posted; judging feedback form + interview question bank links; **Table 9-1: the 1:00 "chime" for FLOWER ownership unlocked replaced the `[TBD]`**. | **Yes** — drivers, match clock |
| **TU05** | 2026-10-15 | 10.8.4 FIELD reset; **G407 note: REPEATED 5+ elements is likely STRATEGIC even with a "keep 4, discard the rest" sorter**; **G408 note: same for opponent NECTAR**; R403 team numbers must be legible at 12 ft — **LED-display numbers explicitly prohibited**. | **Yes** — intake + sorter |
| **TU06** | 2026-10-22 | Digital Animation Award (WPI); **Inspection Checklist v26-27.2**; 9.1 field checklist links; **G401** exceptions restated; **G402 rewritten** — MAJOR FOUL per MATCH, YELLOW CARD if STRATEGIC, columns A-C red / D-F blue, examples spelled out. | **Yes** — AUTO paths |
| **TU07** | 2026-10-29 | **G304 rewritten into conditions A-H**; **G412** violation now "DISABLED and VERBAL WARNING / DISABLED and YELLOW CARD per MATCH if subsequent"; **G419** examples E-G added (disconnect wires, disconnect battery, power off via switch → RED CARD). | **Yes** — pre-match checklist |
| **TU08** | 2026-11-05 | **G405** safe harbour added: elements leaving the FIELD *during scoring attempts*, *because a ROBOT blocked another ROBOT's scoring attempt*, or *because of ROBOT-to-ROBOT interactions* are **not** deliberate ejections and **not** violations. **R612** extended: dynamic / continuous-rotation electrical interfaces (linear sliding contacts, **slip rings**) on a critical power path must be **unmodified COTS**; custom ones prohibited. **T402** wording. | **Yes** — G405 relaxes shot-out-of-bounds fear; R612 constrains rotating power joints |
| **TU09** | 2026-11-12 | **G411 rewritten** into a hoarding rule: an ALLIANCE may not prevent the opposing ALLIANCE from accessing more than 8 SCORING ELEMENTS; VERBAL WARNING / MAJOR FOUL + YELLOW CARD if STRATEGIC. Deleted "GARDEN is not a protected zone". Corralling more than 8 relevant elements into a limited portion of the FIELD including the GARDEN, or actively positioning a ROBOT to prevent access, is likely STRATEGIC. | **Yes** — intake/hoarding strategy |
| **TU10** | 2026-11-19 | Indexed entry: **Table 10-3 BIOBUZZ RP thresholds** shows FIRST Championship TBA, Regional Championships TBA, All Other Events SWARM 16 Points, POLLINATOR 1 4 TIPS, POLLINATOR 2 7 TIPS. No change to the all-other-events numbers; regional/championship remain TBA. | **No new action** — thresholds still TBA for champ/regional |
| **TU11** | not captured | No indexed changelog entry in the MCP (TU11 is not present in the combined index snapshot). | **Re-check source before relying on this row** |
| **TU12** | 2026-12-03 | **G411 clarified**: an ALLIANCE using its own NECTAR and/or POLLEN for typical offensive gameplay is **not** a violation; examples include elements scored in a FLOWER or HIVE and elements CONTROLLED by the ROBOT. Corralling >8 relevant elements into a limited portion including the GARDEN and preventing opposing access remains likely STRATEGIC. | **Yes** — clarifies legal intake/control, keeps hoarding penalty |
| **TU13** | date not captured | No changelog entry captured in the MCP index. Manual section §11 is served at TU13; no rule in §11/§12 inspected (89 rules) has a TU13 change entry. | **Re-check source; do not assume no changes** |
| **TU14** | 2026-12-17 | **10.5.4 PARK criterion** now: "To qualify for PARK points, a ROBOT must move so that it is at least partially in its ALLIANCE'S LOADING ZONE" (Figure 10-7); glossary PARK definition matches. Indexed manual §10/§12/§13 at TU14. | **Yes** — PARK requires moving into the LOADING ZONE; update end-of-match/rehearsal logic |

### 9.2 Facts this file previously had wrong, or merely guessed

| Was | Now |
|---|---|
| "R510 allowed motors list" | **R501**, Table 12-1. There is no R510 motor rule. |
| AprilTag per-CELL split tagged "from the research snapshot", alliance grouping "user-confirmed" | Both are **manual text** (9.9). The guess happened to be right. |
| "No launch-zone restriction surfaced in my research. TODO" | Confirmed: **no launch-zone rule in TU14**; text checked across §11.4 rules. |
| "G410 scope for POLLEN unclear. TODO" | **G410 is NECTAR-only.** POLLEN into a FLOWER is not time-gated. |
| "Starting state: red audience-side CELL up, blue far-side up. TODO(verify Fig 10-2)" | Manual gives only the mnemonic; the per-alliance state is **Event Field Setup Guide V1.0 §11.1** [2026-11-10]: red audience-side up, blue scoring-side up. The third-party guess was right. §2.7, §2.12. |
| "Tip threshold is not in the manual, use the ~200 g third-party placeholder" | Primary source found [2026-11-10]: Event Field Setup Guide §12.3 - every HIVE is calibrated to tip at `[8] POLLEN` and at `[3] NECTAR + [3] POLLEN` (≈0.44 lb ≈200 g). Calibration spec, not a rule. §2.7. |
| "TU07 is the latest team update" | **TU08** was latest at 2026-11-10; **TU14** is latest at 2026-12-20. §9.1. |
| G-rule titles only | Full violation text and escalations checked at TU14 in §2.13; **G411 changed in TU09/TU12** (8-element hoarding + offensive-play safe harbour). |
| "Pedro Pathing uses a 144 × 144 in field, same size." | **141.5 × 141.5**, origin at a corner, +x right / +y up, heading CCW, HIVE centre (70.75, 70.75). Not TU-sourced - from Pedro's field diagram. §2.3. |
| "(Ivy was dropped.)" / 2026-11-10 static-shooter, no turret, Ivy autos, ShotMap regression, AutoAim teleop | Stale code snapshot. As of 2026-12-20 the working tree is a turret + voltage-feedforward/flywheel teleop (`RedTeleop`), no autos, no vision, no ShotMap/Ivy code; `RobotConstants` is mostly dead. §1, §3, §5. |
| "PARK = robot at least partially in its LOADING ZONE" | **TU14** adds **"must move so that"** it is at least partially in its ALLIANCE'S LOADING ZONE. §2.9. |
| "Code revisions don't require re-inspection [I303.D]" | Citation obsolete/wrong; current manual §3.3.2 Re-Inspection lists revision of ROBOT code among the exceptions. §1. |
| "Build green 2026-11-10 with 18 passing ShotRegression tests" | Those tests and classes no longer exist. On 2026-12-20 the build is green but `testDebugUnitTest` is `NO-SOURCE` (no tests). §6. |

### 9.3 Game facts the TUs moved (already reflected above)

- HIVE "bottom above TILES" = **30.6 in** (TU01).
- AprilTags **30-45**, audience/opposite split is manual text.
- The **1:00 audio cue is a "chime"** (TU04).
- **R503 = 8 motors / 8 servos** (TU00); **R504.C explicitly permits CR-servo modification** — legal (though current turret is a standard encoder motor).
- **G402 is a MAJOR FOUL per MATCH** with STRATEGIC escalation (TU06).
- **G411** since TU09: alliance may not prevent opposing alliance access to more than 8 scoring elements; TU12
  adds typical offensive use of own elements is not a violation.
- **PARK** since TU14 requires moving so the robot is at least partially in its alliance's LOADING ZONE.
- **TU10 / Table 10-3:** regional/championship thresholds still TBA; all-other-events 16 / 4 / 7.

### 9.4 Still open after TU14

1. ~~HIVE tip threshold~~ — resolved by Event Field Setup Guide V1.0 §12.3 (`[8] POLLEN` or `[3] NECTAR + [3] POLLEN`; must not tip at `[3] NECTAR + [2] POLLEN`; ARENA FAULT if out of calibration, Q&A #46). `TODO(measure on your practice HIVE)`.
2. **Raised-CELL mouth height/coordinates** — not in the manual or field guides; `TurretConfig` values need provenance (§8 item 1).
3. ~~Which CELL starts up per alliance~~ — resolved by Event Field Setup Guide V1.0 §11.1 (red 34-37, blue 42-45 up; `[3] NECTAR` in each).
4. **Regional / Championship RP thresholds** — still TBA in Table 10-3 as of TU14.
5. Whether the up/down CELL tag-row height difference is usable for state detection — `TODO`; no vision code currently.
6. Pedro frame ↔ field orientation mapping (audience corner) — `TODO`; verify current start poses.
7. **CELL mouth field coordinates** — `TurretConfig` has numbers but no CAD/measurement record; `TODO(verify)`.
8. Current code hazards/verification items — see §8 items 9-12 (turret, duplicate constants, `bulkManual` NPE, missing autos, etc.).

### 9.5 How to refresh this section

1. Run the MCP `sync_status` first - it names the indexed manual/TU/Q&A versions without fetching anything.
2. `recent_changes` with `since: "<current TU>"` (or an ISO date) lists every rule a TU touched, with a one-line
   excerpt. `search_changes` finds a rule's TU history. **Neither is current rule text** - follow up with
   `get_rule`. Remember the index can miss TUs (TU11/TU13 at this snapshot), so check the live source too.
3. Fetch `https://ftc-resources.firstinspires.org/ftc/game` - it states the current TU version and date.
4. The TU PDFs are not text-fetchable by the tooling that wrote this file. Extract locally: download
   `tu-combined`, then run a PDF text extractor over it.
5. Fetch `https://ftc-resources.firstinspires.org/ftc/game/cm-html` for the consolidated manual as text.
6. **The field guides move separately from the TUs** and carry facts the manual does not (HIVE starting state,
   tip calibration). Query them through `search_rules` with the section filter (`section: "initial"` or
   `"event"`). They have no rule IDs, so `get_rule` will not find them.
7. Update §9.1, then every inline claim in §2 it invalidates, then §9.4. Do not leave a stale `[MANUAL]` tag behind.

---

## 10. References

- Game and season hub: `ftc.game` · Manual: `ftc.game/manual` · HTML: `ftc.game/cm-html` · Scoring calculator: `ftc.game/calculator`
- Team Updates: `https://ftc-resources.firstinspires.org/ftc/game/tu-latest` (latest, PDF) ·
  `https://ftc-resources.firstinspires.org/ftc/game/tu-combined` (**combined TU00 → latest** - use this one) ·
  season page with live version strings `https://ftc-resources.firstinspires.org/ftc/game`
- Q&A opened Sep 28, 2026
- SolversLib docs `https://docs.seattlesolvers.com` (+`.md`, `/llms.txt`) · Quickstart `github.com/FTC-23511/SolversLib-Quickstart`
- Pedro docs `https://pedropathing.com/docs/pathing` · Ivy docs `https://pedropathing.com/docs/ivy`
- Third-party BIOBUZZ tools (unverified, useful for ideas): `Lazer2077/BIOBUZZ_Simulator`, `patricio-jijon/biobuzz-shooter-bench`
- Reference code (DECODE era): `RevAmped-Decode-V2`, `FTC-23849-DECODE`
