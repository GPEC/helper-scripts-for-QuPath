/*
 * Rename the class assigned to annotations.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project containing annotations.
 *
 * Before running:
 *   - Set the metadata filter and old and new class names.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Changes matching annotation classes in place and refreshes the hierarchy.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// Change all annotations with class "OldClass" to "NewClass"
def oldClass = getPathClass("<old_annotation_class_name>")
def newClass = getPathClass("<new_annotation_class_name>")

// === IMAGE INFO ===
// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Below gets the metadata value from the specified metadata key.
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on meatadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    // === RENAME ANNOTAIONS ===
    println "Renaming annotation class" + oldClass + " to annotation class " + newClass + "..."
    getAnnotationObjects().findAll {
        it.getPathClass() == oldClass
    }.each {
        it.setPathClass(newClass)
    }
    
    fireHierarchyUpdate()
} else {
    println "Non-matching metadata key value."
    println "Skipped." 
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()