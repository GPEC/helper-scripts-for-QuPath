/*
 * Apply an object classifier to the current image when its project metadata
 * matches a configured value.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project with the required metadata key populated.
 *   - The named object classifier available in the project.
 *
 * Before running:
 *   - Set object_classifier_name to the classifier to apply.
 *   - Set metadata_key and metadata_key_value_match to select which images
 *     should be processed.
 *
 * Run:
 *   Run from QuPath's script editor with the target project and image open.
 *
 * Effects:
 *   Applies the classifier to the current image when its metadata matches.
 *   Images with non-matching metadata are skipped.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// Name of object classifier
def object_classifier_name = "<object_classifier_name>"

// === IMAGE INFO ===
// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Below gets the metadata value from the specified metadata key.
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on meatadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    runObjectClassifier(object_classifier_name)
} else {
    println "Non-matching metadata key value."
    println "Skipped." 
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()