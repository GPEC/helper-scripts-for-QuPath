/*
 * Rasterize detections of a specified class into a 16-bit TIFF label mask.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project and ImageJ libraries available through QuPath.
 *
 * Before running:
 *   - Set the output directory, detection class, and filename suffix.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Saves one TIFF with unique labels for matching detections; painting order determines overlaps and 16-bit labels are limited to 65,535 objects.
 */

// === PARAMETERS ===
def output_directory_name = "<output_directory_name>"
def detectionClassName = "<channel_name>"
def filename_suffix_excl_tif = "" // e.g. "_labeled" will produce "image_name_labeled.tif"

// === LIBRARIES ===
import qupath.lib.regions.RegionRequest
import qupath.lib.roi.interfaces.ROI
import qupath.imagej.tools.IJTools
import ij.process.ShortProcessor
import ij.ImagePlus

// === MAIN ===
def imageData = getCurrentImageData()
def server = imageData.getServer()

// Output path
def outputDir = buildFilePath(PROJECT_BASE_DIR, output_directory_name)
mkdirs(outputDir)

def name = GeneralTools.stripExtension(server.getMetadata().getName())
def path = buildFilePath(outputDir, name + filename_suffix_excl_tif + ".tif")

// Downsample factor
double downsample = 1

// Dimensions at export resolution
int width = (int)(server.getWidth() / downsample)
int height = (int)(server.getHeight() / downsample)

// Create 16-bit image for labels
// (supports up to 65535 cells)
def ip = new ShortProcessor(width, height)

def detections = getDetectionObjects().findAll {
    it.getPathClass()?.toString() == detectionClassName
}

// Assign unique label IDs
int label = 1

detections.each { detection ->

    ROI roi = detection.getROI()

    if (roi == null)
        return

    // Convert ROI to ImageJ ROI at export resolution
    def ijRoi = IJTools.convertToIJRoi(
        roi,
        RegionRequest.createInstance(
            server.getPath(),
            downsample,
            0,
            0,
            server.getWidth(),
            server.getHeight()
        )
    )

    if (ijRoi == null)
        return

    // Fill ROI with unique integer label
    ip.setValue(label)
    ip.fill(ijRoi)

    label++
}

// Save result
def imp = new ImagePlus("Labels", ip)
ij.IJ.save(imp, path)

println "Saved labeled mask to:" + path