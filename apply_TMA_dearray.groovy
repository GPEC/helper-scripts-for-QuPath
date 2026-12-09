/*
 * Export square-pyramid TIFF patches for TMA cores from a dearrayed image.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project, saved TMA grid, valid pixel calibration for micron-sized patches, and QuPath OME pyramid writer support.
 *
 * Before running:
 *   - Set patch size, whether it is specified in microns, output directory, and optional output-prefix override.
 *
 * Run:
 *   Run from QuPath's Script Editor on the selected project images.
 *
 * Effects:
 *   Writes one OME-TIFF pyramid per valid TMA core under the project; edge patches are clipped and invalid cores are skipped.
 */

// === PARAMETERS ===
def patchSize = <patch_size_in_microns>  // Size of the square patch to extract, in microns
def patchSizeInMicrons = true
def outputDirectoryName = "<output_directory_name>"
def outputPrefixOverride = null

// === LIBRARIES ===
import qupath.lib.images.writers.ome.OMEPyramidWriter

// === IMAGE AND TMA GRID ===
def server = getCurrentServer()
def tmaGrid = getCurrentHierarchy().getTMAGrid()

if (tmaGrid == null) {
    throw new IllegalStateException("The current image has no TMA grid. Run the TMA dearrayer and save the image first.")
}

def cores = tmaGrid.getTMACoreList()
if (cores.isEmpty()) {
    throw new IllegalStateException("The current TMA grid contains no cores.")
}

// === PATCH DIMENSIONS ===
def patchWidthPx
def patchHeightPx
if (patchSizeInMicrons) {
    def calibration = server.getPixelCalibration()
    def pixelWidthMicrons = calibration.getPixelWidthMicrons()
    def pixelHeightMicrons = calibration.getPixelHeightMicrons()
    if (!Double.isFinite(pixelWidthMicrons) || !Double.isFinite(pixelHeightMicrons) ||
            pixelWidthMicrons <= 0 || pixelHeightMicrons <= 0) {
        throw new IllegalStateException("Valid pixel calibration is required when patchSizeInMicrons is true.")
    }
    patchWidthPx = (int)Math.round(patchSize / pixelWidthMicrons)
    patchHeightPx = (int)Math.round(patchSize / pixelHeightMicrons)
} else {
    patchWidthPx = (int)Math.round(patchSize)
    patchHeightPx = patchWidthPx
}

if (patchSize <= 0 || patchWidthPx <= 0 || patchHeightPx <= 0) {
    throw new IllegalArgumentException("patchSize must produce a positive patch width and height.")
}

// === OUTPUT DIRECTORY AND PREFIX ===
if (PROJECT_BASE_DIR == null) {
    throw new IllegalStateException("Open a QuPath project before running this script.")
}

def outputDirectory = new File(buildFilePath(PROJECT_BASE_DIR, outputDirectoryName))
if (!outputDirectory.exists() && !outputDirectory.mkdirs()) {
    throw new IOException("Could not create output directory: " + outputDirectory.getAbsolutePath())
}
if (!outputDirectory.isDirectory()) {
    throw new IOException("Output path is not a directory: " + outputDirectory.getAbsolutePath())
}

def imageName = getProjectEntry()?.getImageName() ?: server.getMetadata().getName()
def outputPrefix = outputPrefixOverride ?: imageName.replaceFirst(/\.[^.]+$/, "")
outputPrefix = outputPrefix.replaceAll("[^A-Za-z0-9._-]", "_")

println "Exporting ${cores.size()} TMA cores from ${imageName}"
println "Patch size: ${patchWidthPx} x ${patchHeightPx} pixels"
println "Output directory: ${outputDirectory.getAbsolutePath()}"

// === EXPORT CORES ===
def exportedCount = 0
def skippedCount = 0
def usedLabels = new HashSet<String>()

cores.eachWithIndex { core, index ->
    def coreName = core.getName()
    def label = coreName ?: "core_${index + 1}"
    label = label.replaceAll("[^A-Za-z0-9._-]", "_")
    if (!usedLabels.add(label)) {
        throw new IllegalStateException("Duplicate output label after filename cleanup: " + label)
    }

    if (core.isMissing()) {
        println "Skipping missing core ${label}"
        skippedCount++
        return
    }
    if (!core.hasROI()) {
        println "Skipping core without an ROI: ${label}"
        skippedCount++
        return
    }

    def roi = core.getROI()
    int centerX = (int)Math.floor(roi.getCentroidX())
    int centerY = (int)Math.floor(roi.getCentroidY())
    int requestedX = centerX - (int)(patchWidthPx / 2)
    int requestedY = centerY - (int)(patchHeightPx / 2)
    int x = Math.max(0, requestedX)
    int y = Math.max(0, requestedY)
    int x2 = Math.min(server.getWidth(), requestedX + patchWidthPx)
    int y2 = Math.min(server.getHeight(), requestedY + patchHeightPx)
    int width = x2 - x
    int height = y2 - y

    if (width <= 0 || height <= 0) {
        println "Skipping core whose crop is outside the image: ${label}"
        skippedCount++
        return
    }

    def outputPath = new File(outputDirectory, "${outputPrefix}_${label}.ome.tif").getAbsolutePath()
    println "Writing ${label}: region (${x}, ${y}, ${width}, ${height})"

    def series = new OMEPyramidWriter.Builder(server)
            .region(x, y, width, height)
            .name(label)
            .tileSize(512)
            .scaledDownsampling(2.0)
            .parallelize()
            .build()
    series.writePyramid(outputPath)
    exportedCount++
}

println "TMA core export complete. Exported: ${exportedCount}; skipped: ${skippedCount}."