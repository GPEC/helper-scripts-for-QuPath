/*
 * Run a single-channel StarDist model within matching annotations.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - The StarDist QuPath extension, a valid TensorFlow model path, and calibrated pixel size.
 *
 * Before running:
 *   - Set the metadata filter, annotation class, model path, channel, threshold, pixel size, and expansion.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Creates StarDist detections and can add shape and intensity measurements.
 * 
 * Notes:
 * This script is based on the general template for cell detection using StarDist in QuPath.
 * 
 * If you use this in published work, please remember to cite *both*:
 *  - the original StarDist paper (https://doi.org/10.48550/arXiv.1806.03535)
 *  - the original QuPath paper (https://doi.org/10.1038/s41598-017-17204-5)
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// relevant annotation classes
def annotationClassName = "<annotation_class_name>"

// StarDist inputs
// IMPORTANT! Replace this with the path to your StarDist model
// that takes a single channel as input (e.g. dsb2018_heavy_augment.pb)
// You can find some at https://github.com/qupath/models
// (Check credit & reuse info before downloading)
def modelPath = "<path_to_stardist_model>"
def channelsParameter = "<channel_name>"                // Extract channel by name
// Edit normalizePercentiles in BUILD STARDIST    // Percentile normalization
def thresholdParameter = 0.5                      // Probability (detection) threshold
def pixelSizeParameter = <microns_per_pixel>      // Expand nuclei to approximate cell boundaries
int cellExpansionParameter = 0                    // Expand nuclei to approximate cell boundaries
// Edit measureIntensity in BUILD STARDIST        // Add shape measurements
// Edit mesasureShape in BUILD STARDIST           // Add cell measurements (in all compartments)

// === LIBRARIES ===
import qupath.ext.stardist.StarDist2D
import qupath.lib.scripting.QP

// === IMAGE INFO ===
// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Below gets the metadata value from the specified metadata key.
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on meatadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    // Get matching annotations
    def toSelect = getAnnotationObjects().findAll {
        it.getPathClass()?.getName() == annotationClassName
    }
    removeSelectedObjects()
    selectObjects(toSelect)
    println "Selected " + toSelect.size() + " annotations of class '" + annotationClassName + "'"
    
    // === BUILD STARDIST ===
    def stardist = StarDist2D
        .builder( modelPath )
        .channels( channelsParameter )            // Extract channel called 'DAPI'
        .normalizePercentiles(1, 99)             // Percentile normalization
        .threshold( thresholdParameter )              // Probability (detection) threshold
        .pixelSize( pixelSizeParameter )              // Resolution for detection
        .cellExpansion( cellExpansionParameter )            // Expand nuclei to approximate cell boundaries
//        .measureShape()              // Add shape measurements
//        .measureIntensity()          // Add cell measurements (in all compartments)
        .build()
    	
    // Define which objects will be used as the 'parents' for detection
    // Use QP.getAnnotationObjects() if you want to use all annotations, rather than selected objects
    def pathObjects = QP.getSelectedObjects()
    
    // === RUN STARDIST ===
    // Run detection for the selected objects
    def imageData = QP.getCurrentImageData()
    if (pathObjects.isEmpty()) {
        QP.getLogger().error("No parent objects are selected!")
        return
    }
    stardist.detectObjects(imageData, pathObjects)
    stardist.close() // This can help clean up & regain memory
} else {
    println "Non-matching metadata key value."
    println "Skipped." 
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()