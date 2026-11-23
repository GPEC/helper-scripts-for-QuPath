/*
 * Run several tissue pixel classifiers without merging their results.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project containing the four named pixel classifiers.
 *
 * Before running:
 *   - Set the metadata filter, minimum annotation area, and minimum hole size; classifier names are configured in the script.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Deletes existing annotations and creates separate classifier-derived annotations.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// Object filters
minAnnotationArea = 100
minHoleSize = 10

// Add/Remove thresholds in APPLY PIXEL CLASSIFIER

// === IMAGE INFO ===
// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Get the metadata value for the specified metadata key
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on meatadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    println "Matching metadata key value."
    
    // === REMOVE PREVIOUS ANNOTATIONS ===
    selectAnnotations()
    removeSelectedObjects()
    resetSelection()
    
    // === APPLY PIXEL CLASSIFIER ===
    println "Running pixel classifiers for relevant channels..."
    //createAnnotationsFromPixelClassifier("{classifier_name}", minAnnotationArea, minHoleSize)
    createAnnotationsFromPixelClassifier("tissue_detection_channel_POLQ-555-Second (2)_pixel_depth_16", minAnnotationArea, minHoleSize)
    createAnnotationsFromPixelClassifier("tissue_detection_channel_PH2AX-555-Cust_pixel_depth_16", minAnnotationArea, minHoleSize)
    createAnnotationsFromPixelClassifier("tissue_detection_channel_Ki67-647-CST_pixel_depth_16", minAnnotationArea, minHoleSize)
    createAnnotationsFromPixelClassifier("tissue_detection_channel_DAPI_R05_pixel_depth_16", minAnnotationArea, minHoleSize)
} else {
    println "Non-matching metadata key value."
    println "Skipped."
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()