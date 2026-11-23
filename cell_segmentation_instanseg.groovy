/*
 * Run an InstanSeg model within matching annotations.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - The InstanSeg extension, valid model path, device, and channel extractors.
 *
 * Before running:
 *   - Set the metadata filter, annotation class, model path, device, input channels, tile padding, thread count, and tile dimensions.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Creates InstanSeg detections beneath matching annotations and may add measurements.
 */

// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// === PARAMETERS ===
def annotationClassName = "<annotation_class_name>"
def modelPathParameter = "<path_to_instanseg_model>"
def deviceParameter = "gpu" // try "mps" on Apple silicon, or "gpu" if you have an Nvidia GPU
def inputChannelsParameter = [
            ColorTransforms.createChannelExtractor("<channel_name>"),
            ]
def interTilePaddingParameter = 32 // default is 32
def makeMeasurementsParameter = false // true to make measurements for each detected object, false to skip
def nThreadsParameter = 4 // default is 4
def randomColorsParameter = false // true to assign random colors to each detected object, false to use a single color for all objects
def tileDimsParameter = 1024 // default is 512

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
    
    // === RUN INSTANSEG ===
    qupath.ext.instanseg.core.InstanSeg.builder()
        .modelPath(modelPathParameter)
        .device(deviceParameter)
        .inputChannels(inputChannelsParameter)
        .interTilePadding(interTilePaddingParameter)
        .makeMeasurements(makeMeasurementsParameter)
        .nThreads(nThreadsParameter)
        .randomColors(randomColorsParameter)
        .tileDims(tileDimsParameter)
        .build()
        .detectObjects()
} else {
    println "Non-matching metadata key value."
    println "Skipped." 
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()