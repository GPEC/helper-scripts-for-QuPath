/*
 * Build a refined tissue-area polygon from tissue detections, exclusions, and inclusions.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project containing the configured tissue, exclusion, and inclusion annotations.
 *
 * Before running:
 *   - Set the metadata filter and tissue, exclusion, inclusion, and output class names.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Creates the refined tissue area and deletes all other annotations.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// annotation classes
def tissueClassName = "tissue_detection"
def exclusionClassName = "manual_exclusion"
def inclusionClassName = "manual_inclusion"
def outputClassName = "tissue_area"

// === LIBRARIES ===
import qupath.lib.objects.PathObjects
import qupath.lib.roi.GeometryTools

// === IMAGE INFO ===
// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()


// Below gets the metadata value from the specified metadata key.
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on meatadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    // === GET ANNOTATIONS ===
    def annotations = getAnnotationObjects()
    
    def tissue = annotations.findAll { it.getPathClass()?.getName() == tissueClassName }
    def exclusions = annotations.findAll { it.getPathClass()?.getName() == exclusionClassName }
    def inclusions = annotations.findAll { it.getPathClass()?.getName() == inclusionClassName }
    
    if (tissue.isEmpty()) {
        println "No " + tissueClassName + " annotation found!"
        println "Skipped."
        return
    }
    
    // === UNION ALL TISSUE (FIXED) ===
    def geom = tissue[0].getROI().getGeometry()
    for (int i = 1; i < tissue.size(); i++) {
        geom = geom.union(tissue[i].getROI().getGeometry())
    }
    
    // === SUBTRACT EXCLUSIONS ===
    exclusions.each { excl ->
        geom = geom.difference(excl.getROI().getGeometry())
    }
    
    // === ADD INCLUSIONS ===
    inclusions.each { incl ->
        geom = geom.union(incl.getROI().getGeometry())
    }
    
    // === FIX INVALID GEOMETRY ===
    geom = geom.buffer(0)
    
    // === CONVERT BACK TO ROI ===
    def plane = tissue[0].getROI().getImagePlane()
    def roi = GeometryTools.geometryToROI(geom, plane)
    
    // === CREATE NEW ANNOTATION ===
    def newAnnotation = PathObjects.createAnnotationObject(roi)
    newAnnotation.setPathClass(getPathClass(outputClassName))
    addObject(newAnnotation)
    
    // ===REMOVE OTHER ANNOTATIONS===
    def allAnnotations = getAnnotationObjects()
    
    // Find annotations to remove (everything NOT tissue_detection)
    def toRemove = allAnnotations.findAll {
        it.getPathClass()?.getName() != outputClassName
    }
    
    // Remove them in one go
    removeObjects(toRemove, true)
    
    println "Removed " + toRemove.size() + " annotations."


} else {
    println "Non-matching metadata key value."
    println "Skipped."    
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()