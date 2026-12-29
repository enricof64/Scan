# Scan engine — separable surface

The detection / refinement / correction code is usable without the rest of
the app. Entry point: [`ScanEngine`](../app/src/main/java/io/github/enricof64/scan/ScanEngine.kt)
(implementation: `OpenCvScanEngine`).

| Call | Does |
|---|---|
| `detect(bitmap, strategy)` | document quad (TL,TR,BR,BL, 8 floats) or null |
| `refine(still, initial, strategy)` | full-res post-capture pass + plausibility gate (`needsCheck`) |
| `check(quad, w, h)` | pure-geometry plausibility verdict |
| `warp(src, quad)` | perspective-corrected page |
| `deskew(page)` / `filter(page, filter)` / `isSharp(frame)` | page clean-up and blur gate |

## Dependencies

Only `android.graphics.Bitmap` and OpenCV (plus ONNX Runtime if the optional
`DocAligner` second-opinion detector is injected through
`ScanPipeline.learnedDetector`). The engine files import nothing from
`data` (Room/DataStore), `ui`, `update`, CameraX, or the feedback uploader;
`EngineIsolationTest` fails the build if that regresses.

**Not part of the engine, do not copy into a host app:** `FeedbackUploader`,
`UploadPayloads`, `update/*`, the Room layer, `PdfExporter`, `PageOcr`
(returns "unavailable" in this fork).

## Strategies

`LearnedStrategy.OFF` (Canny v19, default), `HYBRID` (Canny first, learned
second opinion; Plan A, see [PLANS.md](PLANS.md)), `LEARNED_FIRST`
(benchmark only). Without an injected learned detector every strategy is
plain Canny.

## Licence

Files derived from upstream keep their Apache-2.0 notices; a host project
under another licence must keep them per file.

## Evaluating off the UI

`scripts/feedback-eval/run.sh --gold --require-pass` (instrumented, needs a
device or emulator) and `DocumentEvalBenchmark` (per-image `hyBranch`,
`hyCannySup`, `hyLearnedSup`, `hyBgEdgeFrac`, IoU, ms). The gold photos are
private and live outside git.
