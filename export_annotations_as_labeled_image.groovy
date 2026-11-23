/*
 * Rasterize annotations into a 16-bit TIFF label mask.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project and ImageJ libraries available through QuPath.
 *
 * Before running:
 *   - Set the metadata filter, output subdirectory, and filename suffix; verify that output_directory_name is defined.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Saves full-resolution labeled TIFFs with a unique label per annotation; overlapping annotations are overwritten in painting order.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// Define output path
def outputPath = buildFilePath(PROJECT_BASE_DIR, metadata_key)

// Define suffix to append to filename (before .tif)
def filename_suffix_excl_tif = ""

// === LIBRARIES ===
import qupath.lib.regions.RegionRequest
import qupath.lib.roi.interfaces.ROI
import qupath.imagej.tools.IJTools
import ij.process.ShortProcessor
import ij.ImagePlus

// === IMAGE INFO ===
// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Below gets the metadata value from the specified metadata key.
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on meatadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {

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

    // Get all cell detections
    def detections = getAnnotationObjects()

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
} else {
    println "Non-matching metadata key value."
    println "Skipped."   
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()