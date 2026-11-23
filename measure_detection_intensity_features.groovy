/*
 * Add shape and standard intensity measurements to existing detections.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project with images calibrated in microns.
 *
 * Before running:
 *   - Set the metadata filter and desired measurement pixel size.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Adds shape and intensity features to detections and refreshes the hierarchy; compatible H&E images use deconvolved measurements.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// InstanSeg's preferred pixel size for this image/model, in microns per pixel
def measurementPixelSizeMicronsParameter = <microns_per_pixel>

// === LIBRARIES ===
import qupath.lib.analysis.features.ObjectMeasurements
import qupath.lib.common.GeneralTools
import qupath.lib.images.servers.TransformedServerBuilder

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
    def pixelCalibration = server.getPixelCalibration()
    def currentPixelSizeMicrons = pixelCalibration.getAveragedPixelSizeMicrons()
    
    if (!(currentPixelSizeMicrons > 0) ||
            Double.isNaN(currentPixelSizeMicrons) ||
            Double.isInfinite(currentPixelSizeMicrons)) {
        throw new IllegalStateException("Image pixel size is not calibrated in microns.")
    }
    
    def downsample = measurementPixelSizeMicronsParameter / currentPixelSizeMicrons
    def nearestIntegerDownsample = Math.round(downsample)
    if (GeneralTools.almostTheSame(downsample, nearestIntegerDownsample, 0.01)) {
        downsample = nearestIntegerDownsample
    }
    
    def detections = getDetectionObjects()
    println "Processing: ${server.getMetadata().getName()}"
    println "Measuring ${detections.size()} detections at ${measurementPixelSizeMicronsParameter} um/pixel"
    
    if (!detections.isEmpty()) {
        def compartments = ObjectMeasurements.Compartments.values().toList()
        def measurements = ObjectMeasurements.Measurements.values().findAll {
            it != ObjectMeasurements.Measurements.VARIANCE
        }
        def shapeFeatures = ObjectMeasurements.ShapeFeatures.values()
    
        def serverBuilder = new TransformedServerBuilder(server)
        def stains = imageData.getColorDeconvolutionStains()
        if (stains != null) {
            def stainNumbers = (1..3).findAll { stainNumber ->
                !stains.getStain(stainNumber).isResidual()
            }
            serverBuilder.deconvolveStains(stains, stainNumbers as int[])
        }
    
        def measurementServer = serverBuilder.build()
        try {
            detections.each { detection ->
                ObjectMeasurements.addShapeMeasurements(
                        detection,
                        measurementServer.getPixelCalibration(),
                        shapeFeatures
                )
                ObjectMeasurements.addIntensityMeasurements(
                        measurementServer,
                        detection,
                        downsample,
                        measurements,
                        compartments
                )
            }
        } finally {
            if (!server.equals(measurementServer)) {
                measurementServer.close()
            }
        }
    
        fireHierarchyUpdate()
    }
} else {
    println "Non-matching metadata key value."
    println "Skipped." 
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()