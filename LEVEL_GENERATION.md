# Level generation

All puzzle code lives in the `:engine` module and is independent of Android.

## Rules recap
- An arrow is a chain of orthogonally adjacent cells from tail to head; the head faces along the last segment.
- Tapping an arrow slides it head-first out of the board while the body follows the same track.
- It can only escape if every cell on the **forward ray** from its head to the edge of the board is empty
  (masked-out holes of silhouette boards count as empty). The ray may never cross the arrow's own body.

Because removing an arrow only ever frees cells, an arrow that can escape stays escapable. So a puzzle is
solvable **iff** repeatedly removing free arrows clears the board; it is unsolvable exactly when some arrows
block each other in a cycle.

## Generator: partition and peel (`PuzzleGenerator`)
1. **Partition** the playable cells into snake-shaped bodies with seeded random walks. Walk length follows
   the tier (2–3 cells for Beginner up to 3–10 for Grandmaster) and *windiness* controls how often walks turn,
   producing straight, L, U, zigzag and winding arrows. Isolated single cells are attached to a neighbouring end.
2. **Peel**: repeatedly pick a remaining body that has an end whose forward ray is clear of every other
   remaining body; put the arrowhead on that end and remove the body. The peel order is a valid solution by
   construction, so circular dependencies cannot be produced.
3. **Unstick**: if nothing can be peeled, split a body so one half can leave; as a last resort drop the smallest
   body (leaving an empty cell).

Deep bodies can only leave after everything in front of them, which gives long dependency chains and few
initial choices on large boards. Several candidates are generated per level and the best is kept by a score
that rewards depth (number of solving "waves"), few initially-free arrows, density and closeness to the
target arrow count.

## Validation (`PuzzleSolver`)
The solver shares no code with the generator. `validate()` checks that every arrow lies on playable cells,
no bodies overlap, no arrow points into itself, the arrow count is inside the tier range, and that greedy
removal clears the board (reporting the stuck arrows of any cycle). The shipped-level test also replays the
solver's order through the real `PuzzleSession` game engine.

## Determinism
`SeededRandom` is SplitMix64 implemented in plain Kotlin, so a seed gives the same puzzle on every device and
on a future port. Classic level *n* uses `SeededRandom.mix("Arrovexa", GENERATOR_VERSION, n)`. Daily, Relax,
Expert and Endless puzzles have their own seed spaces (`ModePuzzles`).

## Difficulty bands (`LevelCatalog`)
| Levels | Tier | Arrows | Arrow length |
|---|---|---|---|
| 1–20 | Beginner | 3–8 | 2–3 (levels 1–8 hand-designed) |
| 21–50 | Easy | 8–15 | 2–4 |
| 51–100 | Normal | 15–25 | 2–5 |
| 101–200 | Intermediate | 25–40 | 2–6 |
| 201–400 | Hard | 40–60 | 2–7 |
| 401–600 | Expert | 60–80 | 3–8 |
| 601–800 | Master | 80–120 | 3–9 |
| 801–1000 | Grandmaster | 120–180 | 3–10 |

Within a tier, the target count, windiness and blocking bias rise with the level number. Every 6th level from
54 onward is a silhouette board (19 shapes); the two largest tiers use only compact silhouettes.

## The shipped pack
`app/src/main/assets/levels/classic_v1.txt` holds levels 1–1000, one per line:
`key|DIFFICULTY|shape|width|height|mask|x,y:MOVES;x,y:MOVES;…`. It is produced by
`./gradlew :engine:exportLevels`, which validates every level and re-rolls any duplicate layout.
`LevelCatalogTest.shippedPackMatchesTheGenerator` fails if the pack and generator ever drift apart.

## Expanding beyond 1,000 levels
Levels above 1,000 are generated on demand at Grandmaster difficulty from their seed, so nothing else is needed.
To ship more pre-validated levels, raise `INITIAL_LEVELS`, run `exportLevels`, and bump `GENERATOR_VERSION`
only if you change the algorithm (this changes every generated layout, so ship it as a new pack file).
