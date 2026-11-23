/*
 * Delete all hierarchy objects from images matching a metadata filter.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project.
 *
 * Before running:
 *   - Set the metadata filter carefully.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Removes all objects, including annotations and detections, from matching images.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// === IMAGE INFO ===
// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Below gets the metadata value from the specified metadata key.
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on metadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    // === DELETE ALL OBJECTS ===
    // Remove all objects from the current image
    removeAllObjects()
    
    // Update the viewer
    fireHierarchyUpdate()
} else {
    println "Non-matching metadata key value."
    println "Skipped." 
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()