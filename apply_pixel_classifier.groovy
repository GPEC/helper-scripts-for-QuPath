/*
 * Apply a pixel classifier to annotations of a configured class when project metadata matches.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project, matching annotation class, and installed pixel classifier.
 *
 * Before running:
 *   - Set the metadata filter, annotation class, classifier name, minimum annotation area, and minimum hole size.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Creates classifier-derived annotations for matching images; clears the existing selection first.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// relevant annotation classes
def annotationClassName = "<annotation_class_name>"

// Name of object classifier
def pixelClassifierName = "<pixel_classifier_name>"
int minAnnotationArea = 0
int minHoleSize = 0

// === IMAGE INFO ===
// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Below gets the metadata value from the specified metadata key.
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on meatadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    // === SELECT PARENT ANNOTATION ===
    def toSelect = getAnnotationObjects().findAll {
        it.getPathClass()?.getName() == annotationClassName
    }
    removeSelectedObjects()
    selectObjects(toSelect)
    def pathObjects = getSelectedObjects()
    if (pathObjects.isEmpty()) {
        throw new Exception("No annotation selected.")
    }
    println "Selected " + toSelect.size() + " annotations of class '" + annotationClassName + "'"
    
    // === APPLY PIXEL CLASSIFIER ===
    println "Running pixel classifiers for relevant channels..."
    createAnnotationsFromPixelClassifier(pixelClassifierName, minAnnotationArea, minHoleSize)
} else {
    println "Non-matching metadata key value."
    println "Skipped." 
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()