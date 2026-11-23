/*
 * Create intersection annotations between two configured annotation classes.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project with the required geometry support and annotation classes.
 *
 * Before running:
 *   - Set the metadata filter and the two annotation class names.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Creates new intersection annotations; running again can create duplicate results.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// relevant annotation classes
def annotationClassNameA = "<annotation_class_name_A>"
def annotationClassNameB = "<annotation_class_name_B>"

// === IMAGE INFO ===
// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Below gets the metadata value from the specified metadata key.
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on meatadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    // === ANNOTATION INTERSECT ===
    def annsA = getAnnotationObjects().findAll {
        it.getPathClass()?.getName() == annotationClassNameA
    }
    def annsB = getAnnotationObjects().findAll {
        it.getPathClass()?.getName() == annotationClassNameB
    }
    def results = []
    annsA.each { a ->
        def geomA = a.getROI().getGeometry()
    
        annsB.each { b ->
            def geomB = b.getROI().getGeometry()
    
            if (geomA.intersects(geomB)) {
    
                def roi = RoiTools.combineROIs(
                    a.getROI(),
                    b.getROI(),
                    RoiTools.CombineOp.INTERSECT
                )
    
                if (roi != null && !roi.isEmpty()) {
                    def obj = PathObjects.createAnnotationObject(roi)
                    obj.setPathClass(getPathClass("intersection"))
                    results << obj
                }
            }
        }
    }
    addObjects(results)
    println "Created " + results.size() + " intersection annotations"
} else {
    println "Non-matching metadata key value."
    println "Skipped." 
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()