/*
 * Convert detections to annotations, optionally removing the original objects.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project containing detections.
 *
 * Before running:
 *   - Set the metadata filter, whether to remove original objects, and whether to resolve hierarchy.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Adds an annotation per detection; if configured, deletes the original detections and resolves hierarchy.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// Remove detections when converting?
def removeOriginalObjects = false

// resolve hieararchy?
def resolveHierarchyParameter = true

// === IMAGE INFO ===
// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Below gets the metadata value from the specified metadata key.
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on metadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    // === CONVERT DETECTIONS TO ANNOTATIONS ===
    def detections = getDetectionObjects()
    def newAnnotations = detections.collect {
        return PathObjects.createAnnotationObject(it.getROI(), it.getPathClass(), it.getMeasurementList())
    }
    addObjects(newAnnotations)
    // remove original objects depending on parameter
    if (removeOriginalObjects) {
        removeObjects(detections)
    }
    
    // resolve hierarchy depending on parameter
    if (resolveHierarchyParameter) {
        resolveHierarchy()
    }
} else {
    println "Non-matching metadata key value."
    println "Skipped." 
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()