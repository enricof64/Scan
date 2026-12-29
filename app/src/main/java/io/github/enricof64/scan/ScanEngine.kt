package io.github.enricof64.scan

import android.graphics.Bitmap

/**
 * The scan engine as one narrow, consumable surface: bitmap in, document
 * quad / corrected page out. This is the seam a host app (e.g. a file
 * manager with its own UI, storage and upload) links against.
 *
 * Contract (see docs/ENGINE.md):
 *  - Depends only on `android.graphics.Bitmap` and OpenCV. NO Room, DataStore,
 *    Compose/UI, CameraX, ViewModel or network classes; the files behind it
 *    ([ScanPipeline], [CaptureRefine], [QuadPlausibility], [ScanFilters],
 *    [Deskew], [Sharpness], [FilterPixels], [LensPicker], [QuadIou]) import
 *    nothing from `data`, `ui`, `update` or the feedback uploader.
 *  - Quads are TL, TR, BR, BL as 8 floats in the bitmap's pixel space.
 *  - Every call is synchronous and CPU-bound: call from a background thread.
 *  - The optional learned (second-opinion) detector is injected through
 *    [ScanPipeline.learnedDetector]; without it every strategy degrades to
 *    plain Canny.
 */
interface ScanEngine {
    /** Detect the document quad, or null when nothing plausible is found. */
    fun detect(src: Bitmap, strategy: LearnedStrategy = LearnedStrategy.OFF): FloatArray?

    /** Full-resolution post-capture refinement with plausibility gating. */
    fun refine(still: Bitmap, initial: FloatArray?, strategy: LearnedStrategy = LearnedStrategy.OFF): CaptureRefine.Result

    /** Plausibility verdict for a quad (pure geometry). */
    fun check(quad: FloatArray?, frameWidth: Int, frameHeight: Int): QuadPlausibility.Verdict

    /** Perspective-correct [src] through [quad] into an upright page bitmap. */
    fun warp(src: Bitmap, quad: FloatArray): Bitmap

    /** Straighten residual text-line tilt (no-op below the significance threshold). */
    fun deskew(page: Bitmap): Bitmap

    /** Apply a page filter; null on failure (e.g. out of memory). */
    fun filter(page: Bitmap, filter: ScanFilter): Bitmap?

    /** Laplacian-variance sharpness gate. */
    fun isSharp(frame: Bitmap): Boolean
}

/** The OpenCV-backed engine: a thin delegate over the existing objects. */
object OpenCvScanEngine : ScanEngine {
    override fun detect(src: Bitmap, strategy: LearnedStrategy): FloatArray? =
        ScanPipeline.detectQuad(src, strategy)

    override fun refine(still: Bitmap, initial: FloatArray?, strategy: LearnedStrategy): CaptureRefine.Result =
        CaptureRefine.refine(still, initial, strategy)

    override fun check(quad: FloatArray?, frameWidth: Int, frameHeight: Int): QuadPlausibility.Verdict =
        QuadPlausibility.check(quad, frameWidth, frameHeight)

    override fun warp(src: Bitmap, quad: FloatArray): Bitmap = ScanPipeline.crop(src, quad)

    override fun deskew(page: Bitmap): Bitmap = ScanPipeline.deskew(page)

    override fun filter(page: Bitmap, filter: ScanFilter): Bitmap? = ScanFilters.apply(page, filter)

    override fun isSharp(frame: Bitmap): Boolean = Sharpness.isSharp(frame)
}
