/*
 * Delete annotations belonging to a specified class.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project containing annotations.
 *
 * Before running:
 *   - Set the metadata filter and annotation class to remove.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Removes all matching annotations and resolves hierarchy.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// Name of the annotation class to delete
def annotationClass = "<annotation_class_name>"

// === IMAGE INFO ===
// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Below gets the metadata value from the specified metadata key.
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on metadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    // === IDENTIFY SPECIFIED ANNOTATIONS ===
    // Get hierarchy
    def hierarchy = getCurrentHierarchy()
    
    // Find annotations with the specified class
    def annotationsToDelete = getAnnotationObjects().findAll {
        it.getPathClass()?.getName() == annotationClass
    }
    
    // === DELETE ANNOTATIONS ===
    // Remove them
    hierarchy.removeObjects(annotationsToDelete, true)
    
    println "Deleted ${annotationsToDelete.size()} annotations of class '${annotationClass}'"
} else {
    println "Non-matching metadata key value."
    println "Skipped." 
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()