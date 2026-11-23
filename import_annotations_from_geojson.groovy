/*
 * Import annotations from GeoJSON files named after project images.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project and corresponding image-named GeoJSON files.
 *
 * Before running:
 *   - Set the metadata filter and GeoJSON directory.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Adds imported objects to the image hierarchy; missing files are skipped and repeated runs may create duplicates.
 */

//===PARAMETERS===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// Define directory containing geoJSON files
def geojsonDir = "<path_to_directory_containing_geoJSON_files>"

// === LIBRARIES ===
import qupath.lib.io.PathIO

// === IMAGE INFO ===
// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Below gets the metadata value from the specified metadata key.
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on meatadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    // Get current image
    def imageData = getCurrentImageData()
    if (imageData == null) {
        print "No image open!"
        return
    }
    
    // Get project + entry
    def project = getProject()
    def entry = project.getEntry(imageData)
    
    // Image name (as shown in project)
    def imageName = entry.getImageName()
    
    // Build GeoJSON path (project root)
    def projectDir = project.getBaseDirectory()
    def geoJsonFile = new File(geojsonDir, imageName + ".geojson")
    
    if (!geoJsonFile.exists()) {
        print "GeoJSON file not found: " + geoJsonFile
        return
    }
    
    print "Importing: " + geoJsonFile

    // use InputStream
    def inputStream = new FileInputStream(geoJsonFile)
    def pathObjects = PathIO.readObjectsFromGeoJSON(inputStream)
    inputStream.close()
    
    // Add to hierarchy
    def hierarchy = imageData.getHierarchy()
    hierarchy.addObjects(pathObjects)

    print "Import complete."
} else {
    println "Non-matching metadata key value."
    println "Skipped." 
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()