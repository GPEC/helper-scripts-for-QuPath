/*
 * Reclassify annotations from one annotation class to another.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project containing annotations.
 *
 * Before running:
 *   - Set the metadata filter and current and new class names; use null for an unclassified source or destination where supported.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Changes matching annotation classes in place and creates the destination class if needed.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// Current class name
def currentClassName = null // null for None / Unclassified annotation class

// Assign new class name
def newClassName = "<new_class_name>" // null for None / Unclassified annotation class

// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Below gets the metadata value from the specified metadata key.
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on meatadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    println "Matching metadata key value."
    // Get (or create) the target class
    def pathClass = getPathClass(newClassName)
    
    // Get all annotations
    def annotations = getAnnotationObjects()
    
    // Filter annotations with current class name and update them
    int count = 0
    annotations.each { ann ->
        if (ann.getPathClass()?.toString() == currentClassName) {
            ann.setPathClass(pathClass)
            count++
        }
    }
    
    println "Updated " + count + " annotation(s) from " + currentClassName + " to '" + newClassName + "'."
} else {
    println "Non-matching metadata key value."
    println "Skipped."   
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()