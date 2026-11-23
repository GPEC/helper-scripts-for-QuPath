/*
 * Generate seeded rectangular sample annotations that overlap tissue.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project containing the configured tissue annotations.
 *
 * Before running:
 *   - Set the metadata filter, tissue and sample classes, rectangle dimensions, attempt limit, and sample count.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Deletes existing sample-area annotations and creates new overlapping rectangles using a stored URI-derived seed; stops if it cannot find a valid rectangle.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// sample area properties
def inputClassName = 'tissue_area'
def outputClassName = 'sample_area'
int widthPx = 512
int heightPx = 512
int maxAttempts = 100
int numSampleAreas = 1

// === LIBRARIES ===
import qupath.lib.objects.PathObjects
import qupath.lib.roi.ROIs
import org.locationtech.jts.geom.Geometry
import java.util.Random

// === IMAGE INFO ===

// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Below gets the metadata value from the specified metadata key.
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on meatadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    // === SET RANDOM SEED ===
    def server = getCurrentServer()
    def uri = server.getURIs()[0].toString()
    long seed = uri.hashCode()
    Random rng = new Random(seed)
    
    // === REMOVE PREVIOUS SAMPLE AREA ===
    // Find matching annotations
    def toRemove = getAnnotationObjects().findAll {
        it.getPathClass()?.toString() == outputClassName
    }
    if (toRemove.isEmpty()) {
        print "No annotations found for class: ${outputClassName}"
    }
    // Remove them
    removeObjects(toRemove, true)
    print "Removed ${toRemove.size()} annotations of class ${outputClassName}" 
    
    // === IDENTIFY ANNOTATIONS AS ONE ===
    def annotations = getAnnotationObjects().findAll {
        it.getPathClass()?.toString() == inputClassName
    }
    
    if (annotations.isEmpty()) {
        print "No annotations found for class: ${inputClassName}"
        return
    }
    
    // === GET COMBINED ROI ===
    // Merge geometries
    def geometries = annotations.collect { it.getROI().getGeometry() }
    
    Geometry combinedGeom = geometries[0]
    for (int i = 1; i < geometries.size(); i++) {
        combinedGeom = combinedGeom.union(geometries[i])
    }
    
    def imagePlane = annotations[0].getROI().getImagePlane()
    def combinedROI = GeometryTools.geometryToROI(combinedGeom, imagePlane)
    
    // === OBTAIN SAMPLE AREAS ===
    double minX = combinedROI.getBoundsX()
    double minY = combinedROI.getBoundsY()
    double maxX = minX + combinedROI.getBoundsWidth()
    double maxY = minY + combinedROI.getBoundsHeight()
    
    sampleAreas = []
    for (int j = 0; j < numSampleAreas; j++) {
        def rectROI = null
        
        for (int i = 0; i < maxAttempts; i++) {
        
            double centerX = minX + rng.nextDouble() * (maxX - minX)
            double centerY = minY + rng.nextDouble() * (maxY - minY)
        
            double x = centerX - widthPx / 2
            double y = centerY - heightPx / 2
        
            def candidateROI = ROIs.createRectangleROI(x, y, widthPx, heightPx, imagePlane)
            Geometry candidateGeom = candidateROI.getGeometry()
        
            // MUST overlap actual tissue
            if (!combinedGeom.intersects(candidateGeom)) {
                continue
            }
    
        // Passed
        rectROI = candidateROI
        sampleAreas.add(rectROI)
        break
        }
        
        if (rectROI == null) {
            print "Failed to find a valid sample."
            return
        }
    }
    
    // === CREATE ANNOTATION ===
    def pathClass = getPathClass(outputClassName)
    sampleAreas.each { rectROI ->
        def newAnnotation = PathObjects.createAnnotationObject(rectROI, pathClass)
        newAnnotation.getMetadata().put("RNG_Seed", seed.toString())
        addObject(newAnnotation)
    }
    
    print "Random ${outputClassName} annotation created."
} else {
    println "Non-matching metadata key value."
    println "Skipped." 
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()