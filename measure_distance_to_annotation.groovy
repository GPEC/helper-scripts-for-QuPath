/*
 * Measure distance to annotation.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project with the required metadata key populated.
 *   - The named object classifier available in the project.
 *
 * Before running:
 *   - Set signed to true or false to select whether to calculate signed or unsigned distances.
 *   - Set metadata_key and metadata_key_value_match to select which images
 *     should be processed.
 *
 * Run:
 *   Run from QuPath's script editor with the target project and image open.
 *
 * Effects:
 *   Calculates signed distances from detections to annotations.
 *   Images with non-matching metadata are skipped.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// Unsigned or signed
signed = false
split_classifications = true

// === IMAGE INFO ===
// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Below gets the metadata value from the specified metadata key.
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on meatadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    if (signed) {
        println "Calculating signed distances from detections to annotations."
        detectionToAnnotationDistancesSigned(split_classifications)
    } else {
        println "Calculating unsigned distances from detections to annotations."
        detectionToAnnotationDistances(split_classifications)
    }
    
} else {
    println "Non-matching metadata key value."
    println "Skipped." 
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()