/*
 * Reduce one annotation class to the count of a reference annotation class.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project containing the configured annotation classes.
 *
 * Before running:
 *   - Set the metadata filter, reference and target classes, and whether excess annotations should be reclassified; set the destination class if reclassifying.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Deletes or reclassifies excess target annotations; the selected excess objects depend on list order.
 */

// === PARAMETERS ===

// Filter by metadata
metadata_key = null
metadata_key_value_match = null

// Class used to determine the desired count
def referenceClassName = "<reference_class_name>"

// Class to be filtered
def targetClassName = "<target_class_name>"

// Optional: move extras to None / Unclassified instead of deleting
def moveToOther = true
def otherClassName = null

// === IMAGE INFO ===

// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Get metadata
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)

println metadata_key + ": " + metadata_key_value

if (metadata_key_value == metadata_key_value_match) {

    println "Matching metadata key value."

    def annotations = getAnnotationObjects()

    // Count reference annotations
    def referenceAnnotations = annotations.findAll {
        it.getPathClass()?.toString() == referenceClassName
    }

    int desiredCount = referenceAnnotations.size()

    println "Found " + desiredCount +
            " annotation(s) of class '" + referenceClassName + "'."

    // Get target annotations
    def targetAnnotations = annotations.findAll {
        it.getPathClass()?.toString() == targetClassName
    }

    println "Found " + targetAnnotations.size() +
            " annotation(s) of class '" + targetClassName + "'."

    if (targetAnnotations.size() <= desiredCount) {

        println "No filtering required."

    } else {

        int toRemove = targetAnnotations.size() - desiredCount

        println "Removing/reclassifying " + toRemove +
                " excess annotation(s)."

        def excessAnnotations = targetAnnotations.drop(desiredCount)

        if (moveToOther) {

            def otherClass = getPathClass(otherClassName)

            excessAnnotations.each {
                it.setPathClass(otherClass)
            }

            println "Moved " + excessAnnotations.size() +
                    " annotation(s) to '" + otherClassName + "'."

        } else {

            removeObjects(excessAnnotations, true)

            println "Deleted " + excessAnnotations.size() +
                    " annotation(s)."
        }
    }
} else {
    println "Non-matching metadata key value."
    println "Skipped."
}

println "Processed: " + getCurrentServer().getMetadata().getName()