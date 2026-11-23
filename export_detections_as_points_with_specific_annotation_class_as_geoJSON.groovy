/*
 * Export selected annotation polygons and matching detection centroids as GeoJSON.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project.
 *
 * Before running:
 *   - Set the metadata filter, annotation class, detection class, and output subdirectory.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Writes one GeoJSON file per image; detections are represented as temporary point annotations and are not changed.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key = null
metadata_key_value_match = null

// Annotation class to export
def annotationClassName = "<annotation_class_name>"

// Detection class to export as points
def detectionClassName = "<channel_name>"

// Define output path
def outputDir = buildFilePath(PROJECT_BASE_DIR, metadata_key)

// === OUTPUT DIRECTORY ===
// Create output directory if it doesn't exist
mkdirs(outputDir)

// === LIBRARIES ===
import qupath.lib.objects.PathObjects
import qupath.lib.roi.ROIs
import qupath.lib.io.PathIO

// === IMAGE INFO ===
println "Processing: " + getCurrentServer().getMetadata().getName()

def entry = getProjectEntry()
def metadata_key_value = entry.getMetadataValue(metadata_key)

println metadata_key + ": " + metadata_key_value

// Perform task based on metadata values
if (metadata_key_value == metadata_key_value_match) {
    def exportObjects = []

    // === Add annotations of specified class ===

    def matchingAnnotations = getAnnotationObjects().findAll {
        it.getPathClass()?.getName() == annotationClassName
    }

    exportObjects.addAll(matchingAnnotations)

    println "Added ${matchingAnnotations.size()} annotations of class '${annotationClassName}'"

    // === Convert matching detections to point annotations ===

    int exportedDetections = 0

    getDetectionObjects().findAll {
        it.getPathClass()?.getName() == detectionClassName
    }.each { det ->

        def roi = det.getROI()

        if (roi == null)
            return

        def pointROI = ROIs.createPointsROI(
            roi.getCentroidX(),
            roi.getCentroidY(),
            roi.getImagePlane()
        )

        def pointAnnotation = PathObjects.createAnnotationObject(
            pointROI,
            det.getPathClass()
        )

        exportObjects << pointAnnotation
        exportedDetections++
    }
    println "Added ${exportedDetections} detections of class '${detectionClassName}' as points"

    // === Export GeoJSON ===

    def outputPath = buildFilePath(
        outputDir,
        entry.getImageName() + ".geojson"
    )

    PathIO.exportObjectsAsGeoJSON(
        new File(outputPath),
        exportObjects
    )

    println "Saved GeoJSON:"
    println outputPath
    println "Total exported objects: ${exportObjects.size()}"
} else {
    println "Non-matching metadata key value."
    println "Skipped."
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()