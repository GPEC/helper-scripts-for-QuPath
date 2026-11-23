/*
 * Apply a pixel classifier independently within matching tissue annotations.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project and installed pixel classifier.
 *
 * Before running:
 *   - Set the metadata filter, tissue annotation class, classifier name, minimum area, and minimum hole size.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Creates classifier-derived annotations inside matching tissue parents and clears the existing selection before processing each parent.
 */

// ===== PARAMETERS =====
def metadata_key = null
def metadata_key_value_match = null

// Relevant annotation class and pixel classifier
def tissueAnnotationClass = '<annotation_class_name>'
def pixelClassifierName = '<pixel_classifier_name>'

// Post-processing parameters
def minArea = 100
def minHoleSize = 10

// ===== IMAGE INFO =====
println "Processing: " + getCurrentServer().getMetadata().getName()

def entry = getProjectEntry()
def metadata_value = entry.getMetadataValue(metadata_key)

println "${metadata_key}: ${metadata_value}"

if (metadata_value == metadata_key_value_match) {

    println "Matching metadata key value."

    // Find tissue annotations
    def tissueAnnotations = getAnnotationObjects().findAll {
        it.getPathClass()?.getName() == tissueAnnotationClass
    }

    if (tissueAnnotations.isEmpty()) {
        println "No '${tissueAnnotationClass}' annotations found."
        return
    }

    println "Found ${tissueAnnotations.size()} tissue annotation(s)."

    // Apply classifier within each tissue annotation
    tissueAnnotations.each { tissue ->

        removeSelectedObjects()
        selectObjects([tissue])

        createAnnotationsFromPixelClassifier(
            pixelClassifierName,
            minArea,
            minHoleSize
        )
    }

    println "Pixel classifier completed."

} else {
    println "Non-matching metadata key value."
    println "Skipped."
}

println "Processed: " + getCurrentServer().getMetadata().getName()