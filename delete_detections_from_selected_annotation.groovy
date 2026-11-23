/*
 * Delete direct child detections beneath the selected annotation.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open image with the target annotation selected.
 *
 * Before running:
 *   - Set the metadata filter and select the intended annotation before running.
 *
 * Run:
 *   Run from QuPath's Script Editor with the target annotation selected.
 *
 * Effects:
 *   Removes the selected annotation's direct child objects.
 */

// === PARAMETERS ===

// Filter by metadata
metadata_key = null
metadata_key_value_match = null

// === IMAGE INFO ===

// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Get metadata
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)

println metadata_key + ": " + metadata_key_value

if (metadata_key_value == metadata_key_value_match) {
    println "Matching metadata key value."

    def obj = getSelectedObject()
    if (obj == null) {
        Dialogs.showErrorMessage("Selection", "Select an annotation first!")
        return
    }

    removeObjects(obj.getChildObjects(), false)
} else {
    println "Non-matching metadata key value."
    println "Skipped."
}

println "Processed: " + getCurrentServer().getMetadata().getName()
