/*
 * Run configured tissue pixel classifiers and merge their annotations into a tissue-detection polygon.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project containing all four named pixel classifiers.
 *
 * Before running:
 *   - Set the metadata filter, minimum annotation area, minimum hole size, and classifier names.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Deletes existing annotations, runs the classifiers, merges their results, and retains only the tissue_detection annotation.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// Object filters
minAnnotationArea = 100
minHoleSize = 10

// Add/Remove thresholds in APPLY PIXEL CLASSIFIER

// === IMAGE INFO ===
// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Get the metadata value for the specified metadata key
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on meatadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    println "Matching metadata key value."
    
    // === REMOVE PREVIOUS ANNOTATIONS ===
    selectAnnotations()
    removeSelectedObjects()
    resetSelection()
    
    // === APPLY PIXEL CLASSIFIER ===
    println "Running pixel classifiers for relevant channels..."
    //createAnnotationsFromPixelClassifier("{classifier_name}", minAnnotationArea, minHoleSize)
    createAnnotationsFromPixelClassifier("tissue_detection_channel_POLQ-555-Second (2)_pixel_depth_16", minAnnotationArea, minHoleSize)
    createAnnotationsFromPixelClassifier("tissue_detection_channel_PH2AX-555-Cust_pixel_depth_16", minAnnotationArea, minHoleSize)
    createAnnotationsFromPixelClassifier("tissue_detection_channel_Ki67-647-CST_pixel_depth_16", minAnnotationArea, minHoleSize)
    createAnnotationsFromPixelClassifier("tissue_detection_channel_DAPI_R05_pixel_depth_16", minAnnotationArea, minHoleSize)


    // === MERGE ANNOTATIONS ===
    println "Merging all annotations..."
    def tissue = getAnnotationObjects()
    def geom = tissue[0].getROI().getGeometry()
    for (int i = 1; i < tissue.size(); i++) {
        geom = geom.union(tissue[i].getROI().getGeometry())
    }
    
    // === FIX INVALID GEOMETRY ===
    geom = geom.buffer(0)
    
    // === CONVERT BACK TO ROI ===
    def plane = tissue[0].getROI().getImagePlane()
    def roi = GeometryTools.geometryToROI(geom, plane)
    
    // === CREATE NEW ANNOTATION ===
    def newAnnotation = PathObjects.createAnnotationObject(roi)
    newAnnotation.setPathClass(getPathClass("tissue_detection"))
    addObject(newAnnotation)
    
    // ===REMOVE OTHER ANNOTATIONS===
    def allAnnotations = getAnnotationObjects()
    
    // Find annotations to remove (everything NOT tissue_detection)
    def toRemove = allAnnotations.findAll {
        it.getPathClass()?.getName() != "tissue_detection"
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