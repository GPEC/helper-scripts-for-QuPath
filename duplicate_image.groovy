/*
 * Create duplicate project entries and optionally rename them using suffixes.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project.
 *
 * Before running:
 *   - Set the metadata filter and suffix list in configs; ensure resulting entry names are unique.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Adds duplicate entries containing image data and synchronizes project changes, increasing project storage use.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// Define duplicates with specified image name suffixes to append
def configs = [
    [suffix: ""]
]

// === IMAGE INFO ===
// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Below gets the metadata value from the specified metadata key.
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on meatadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    // === DUPLICATE IMAGE ===
    def project = getProject()
    def sourceEntry = getProjectEntry()

    for (config in configs) {
        def newName = sourceEntry.getImageName() + config.suffix
        
        // Duplicate image entry AND data
        def newEntry = project.addDuplicate(sourceEntry, true)
        
        newEntry.setImageName(newName)
        println "Created ${newName}"
    }
    project.syncChanges()
} else {
    println "Non-matching metadata key value."
    println "Skipped." 
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()