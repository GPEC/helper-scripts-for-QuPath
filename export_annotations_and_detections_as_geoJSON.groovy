/*
 * Export all annotations and detections as GeoJSON.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project.
 *
 * Before running:
 *   - Set the metadata filter and metadata key used to choose the output subdirectory.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Writes project-relative GeoJSON files named after each image; existing files with the same name may be overwritten.
 */
 
// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// Define output path
def outputPath = buildFilePath(PROJECT_BASE_DIR, metadata_key)

// === OUTPUT DIRECTORY ===
// Create output directory if it doesn't exist
mkdirs(outputPath)

// === IMAGE INFO ===
// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Below gets the metadata value from the specified metadata key.
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on meatadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    // Create filename based on image name
    def imageName = getCurrentServer().getMetadata().getName()
    def filePath = buildFilePath(outputPath, imageName + ".geojson")
    
    // Get all objects
    def objects = getAnnotationObjects() + getDetectionObjects()
    
    println "Exporting " + objects.size() + " objects to: " + filePath
    
    // Export as GeoJSON
    exportObjectsToGeoJson(objects, filePath)
    
    // Done
    println "Export complete."
} else {
    println "Non-matching metadata key value."
    println "Skipped."   
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()